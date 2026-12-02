package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.grpc.testsupport.AbstractTestcontainersTest;
import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SortDirection;

import io.grpc.BindableService;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.data.domain.Sort;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

class GrpcSupportIntegrationTest extends AbstractTestcontainersTest {

  GrpcSupportIntegrationTest(final List<BindableService> bindableServices) {
    super(bindableServices);
  }

  @Test
  void mapsExceptionsToStatusesAndProblemDetails() {
    assertThat(GrpcExceptionMapper.toStatus(new UnauthenticatedException("missing token")).getCode())
        .isEqualTo(Status.Code.UNAUTHENTICATED);
    assertThat(GrpcExceptionMapper.toStatus(new PermissionDeniedException("forbidden")).getCode())
        .isEqualTo(Status.Code.PERMISSION_DENIED);
    assertThat(GrpcExceptionMapper.toStatus(new SecurityException("forbidden")).getCode())
        .isEqualTo(Status.Code.PERMISSION_DENIED);
    assertThat(GrpcExceptionMapper.toStatus(new IllegalArgumentException("bad input")).getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
    assertThat(GrpcExceptionMapper.toStatus(new IllegalStateException("internal")).getCode())
        .isEqualTo(Status.Code.INTERNAL);
    assertThat(GrpcExceptionMapper.toStatus(new IllegalStateException()).getDescription())
        .isEqualTo("Unexpected server error");

    final Map<Status.Code, Integer> httpStatuses =
        Map.ofEntries(
            Map.entry(Status.Code.OK, 200),
            Map.entry(Status.Code.CANCELLED, 499),
            Map.entry(Status.Code.UNKNOWN, 500),
            Map.entry(Status.Code.INVALID_ARGUMENT, 400),
            Map.entry(Status.Code.DEADLINE_EXCEEDED, 504),
            Map.entry(Status.Code.NOT_FOUND, 404),
            Map.entry(Status.Code.ALREADY_EXISTS, 409),
            Map.entry(Status.Code.PERMISSION_DENIED, 403),
            Map.entry(Status.Code.RESOURCE_EXHAUSTED, 429),
            Map.entry(Status.Code.FAILED_PRECONDITION, 400),
            Map.entry(Status.Code.ABORTED, 409),
            Map.entry(Status.Code.OUT_OF_RANGE, 400),
            Map.entry(Status.Code.UNAUTHENTICATED, 401),
            Map.entry(Status.Code.INTERNAL, 500),
            Map.entry(Status.Code.UNAVAILABLE, 503),
            Map.entry(Status.Code.DATA_LOSS, 500),
            Map.entry(Status.Code.UNIMPLEMENTED, 501));
    httpStatuses.forEach(
        (code, expectedStatus) ->
            assertThat(GrpcExceptionMapper.httpStatus(code)).isEqualTo(expectedStatus));

    final StatusRuntimeException statusException =
        Status.NOT_FOUND.withDescription("missing record").asRuntimeException();
    assertThat(GrpcExceptionMapper.toStatus(statusException)).isSameAs(statusException.getStatus());

    MDC.put("traceId", "trace-42");
    try {
      final Metadata trailers =
          GrpcExceptionMapper.toTrailers(
              new IllegalArgumentException("quote \" slash \\ \n \r \t " + (char) 1));
      final String json =
          new String(
              trailers.get(GrpcExceptionMapper.PROBLEM_DETAIL_KEY), StandardCharsets.UTF_8);
      assertThat(trailers.get(GrpcExceptionMapper.TRACE_ID_KEY)).isEqualTo("trace-42");
      assertThat(json)
          .contains("\"traceId\":\"trace-42\"")
          .contains("\\\"")
          .contains("\\\\")
          .contains("\\n")
          .contains("\\r")
          .contains("\\t")
          .contains("\\u0001");
    } finally {
      MDC.remove("traceId");
    }
  }

  @Test
  void convertsInterceptorFailuresAndForwardsSuccessfulCallbacks() {
    final ServerCall<String, String> call = mock();
    final ServerCallHandler<String, String> next = mock();
    final ServerCall.Listener<String> delegate = mock();
    final Metadata headers = new Metadata();
    when(next.startCall(call, headers)).thenReturn(delegate);

    final ServerCall.Listener<String> listener =
        new GrpcExceptionInterceptor().interceptCall(call, headers, next);
    listener.onMessage("request");
    listener.onHalfClose();
    verify(delegate).onMessage("request");
    verify(delegate).onHalfClose();

    when(next.startCall(call, headers)).thenThrow(new IllegalArgumentException("Invalid request"));
    new GrpcExceptionInterceptor().interceptCall(call, headers, next);
    verify(call)
        .close(
            argThat(status -> status.getCode() == Status.Code.INVALID_ARGUMENT),
            any(Metadata.class));

    doReturn(delegate).when(next).startCall(call, headers);
    doThrow(new IllegalStateException("Service failure")).when(delegate).onMessage("request");
    new GrpcExceptionInterceptor()
        .interceptCall(call, headers, next)
        .onMessage("request");
    verify(call)
        .close(
            argThat(status -> status.getCode() == Status.Code.INTERNAL),
            any(Metadata.class));
  }

  @Test
  void normalizesPagingAndAppliesCaseInsensitiveSpecifications() {
    final var defaults = GrpcPagingSupport.toPageable(null, "lastName", "firstName");
    assertThat(defaults.getPageNumber()).isZero();
    assertThat(defaults.getPageSize()).isEqualTo(20);
    assertThat(defaults.getSort().getOrderFor("lastName").getDirection())
        .isEqualTo(Sort.Direction.ASC);

    final SearchPageRequest request =
        SearchPageRequest.newBuilder()
            .setPage(-1)
            .setSize(0)
            .setSortBy("firstName")
            .setSortDirection(SortDirection.SORT_DIRECTION_DESC)
            .build();
    final var requested = GrpcPagingSupport.toPageable(request, "lastName");
    assertThat(requested.getPageNumber()).isZero();
    assertThat(requested.getPageSize()).isEqualTo(20);
    assertThat(requested.getSort().getOrderFor("firstName").getDirection())
        .isEqualTo(Sort.Direction.DESC);

    final Root<Object> root = mock();
    final CriteriaBuilder criteriaBuilder = mock();
    final Predicate predicate = mock();
    when(criteriaBuilder.conjunction()).thenReturn(predicate);
    assertThat(
            GrpcSpecificationSupport.likeIgnoreCase("name", " ")
                .toPredicate(root, null, criteriaBuilder))
        .isSameAs(predicate);

    final Path<String> path = mock();
    final Expression<String> lowerPath = mock();
    when(root.<String>get("name")).thenReturn(path);
    when(criteriaBuilder.lower(path)).thenReturn(lowerPath);
    when(criteriaBuilder.like(lowerPath, "%a\\%%", '\\')).thenReturn(predicate);
    assertThat(
            GrpcSpecificationSupport.likeIgnoreCase("name", "A%")
                .toPredicate(root, null, criteriaBuilder))
        .isSameAs(predicate);
  }

  @Test
  void validatesGrpcInputsAndCompletesOrFailsObservers() {
    final UUID id = UUID.randomUUID();
    assertThat(GrpcErrorSupport.requireText("Ada", "first_name")).isEqualTo("Ada");
    assertThat(GrpcErrorSupport.parseUuid(id.toString(), "id")).isEqualTo(id);
    assertThat(GrpcErrorSupport.notFound("Student", id).getStatus().getCode())
        .isEqualTo(Status.Code.NOT_FOUND);
    assertThat(GrpcErrorSupport.invalidArgument("bad input").getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);

    final StreamObserver<String> successObserver = mock();
    GrpcErrorSupport.execute(successObserver, () -> "success");
    verify(successObserver).onNext("success");
    verify(successObserver).onCompleted();

    final StreamObserver<String> failureObserver = mock();
    GrpcErrorSupport.execute(
        failureObserver,
        () -> {
          throw new IllegalArgumentException("Invalid request");
        });
    verify(failureObserver)
        .onError(
            argThat(
                error ->
                    error instanceof StatusRuntimeException statusException
                        && statusException.getStatus().getCode()
                            == Status.Code.INVALID_ARGUMENT));
  }
}
