package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;

import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.nio.charset.StandardCharsets;
import java.util.Map;

class GrpcExceptionMapperTest {

  @Test
  void shouldMapExceptionsToStandardStatusCodes() {
    assertThat(GrpcExceptionMapper.toStatus(new UnauthenticatedException("x")).getCode())
        .isEqualTo(Status.Code.UNAUTHENTICATED);
    assertThat(GrpcExceptionMapper.toStatus(new PermissionDeniedException("x")).getCode())
        .isEqualTo(Status.Code.PERMISSION_DENIED);
    assertThat(GrpcExceptionMapper.toStatus(new SecurityException("x")).getCode())
        .isEqualTo(Status.Code.PERMISSION_DENIED);
    assertThat(GrpcExceptionMapper.toStatus(new IllegalArgumentException("x")).getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
    Status internal = GrpcExceptionMapper.toStatus(new IllegalStateException("secret"));
    assertThat(internal.getCode()).isEqualTo(Status.Code.INTERNAL);
    assertThat(internal.getDescription()).isEqualTo("Unexpected server error");
  }

  @Test
  void shouldAttachProblemDetailTrailer() {
    var trailers = GrpcExceptionMapper.toTrailers(new UnauthenticatedException("no \"token\""));
    String json =
        new String(trailers.get(GrpcExceptionMapper.PROBLEM_DETAIL_KEY), StandardCharsets.UTF_8);
    assertThat(json)
        .contains("\"status\":401")
        .contains("\"title\":\"UNAUTHENTICATED\"")
        .contains("\"detail\":\"no \\\"token\\\"\"")
        .contains("\"type\":\"https://poc.renatius.de/problems/grpc/unauthenticated\"");
  }

  @Test
  void mapsEveryGrpcStatusCodeToItsHttpStatus() {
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
  }

  @Test
  void preservesStatusRuntimeExceptionsAndFallbackDescriptions() {
    final StatusRuntimeException statusException =
        Status.NOT_FOUND.withDescription("missing record").asRuntimeException();

    assertThat(GrpcExceptionMapper.toStatus(statusException)).isSameAs(statusException.getStatus());
    assertThat(GrpcExceptionMapper.toStatus(new SecurityException(" ")).getDescription())
        .isEqualTo("Permission denied");
    assertThat(GrpcExceptionMapper.toStatus(new IllegalArgumentException()).getDescription())
        .isEqualTo("Invalid argument");
  }

  @Test
  void includesTraceIdAndEscapesJsonControlCharacters() {
    MDC.put("traceId", "trace-42");
    try {
      final String detail = "quote \" slash \\ \n \r \t " + (char) 1;
      final Metadata trailers =
          GrpcExceptionMapper.toTrailers(new IllegalArgumentException(detail));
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
}
