package de.renatius.poc.springboot.rest.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import jakarta.validation.ConstraintViolationException;

import java.util.Set;
import java.util.UUID;

class GlobalRestExceptionHandlerTest {

  @Test
  void doesNotExposeDatabaseDetailsInBadRequestProblemDetail() {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/courses");
    DataIntegrityViolationException exception =
        new DataIntegrityViolationException("constraint fk_internal_schema violated");

    var problem = new GlobalRestExceptionHandler().handleBadRequest(exception, request);

    assertThat(problem.getDetail()).isEqualTo("Request violates a data constraint");
    assertThat(problem.getDetail()).doesNotContain("fk_internal_schema");
  }

  @Test
  void providesFallbackDetailWhenBadRequestExceptionHasNoMessage() {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/courses");
    ConstraintViolationException exception = new ConstraintViolationException(null, Set.of());

    var problem = new GlobalRestExceptionHandler().handleBadRequest(exception, request);

    assertThat(problem.getDetail()).isEqualTo("The request is invalid");
  }

  @Test
  void mapsNotFoundUnauthorizedAndForbiddenExceptionsToProblemDetails() {
    final var handler = new GlobalRestExceptionHandler();
    final var request = new MockHttpServletRequest("GET", "/api/students/42");

    final ProblemDetail notFound =
        handler.handleNotFound(
            new ResourceNotFoundException(
                "Student", UUID.fromString("00000000-0000-0000-0000-000000000042")),
            request);
    final ProblemDetail unauthorized =
        handler.handleUnauthorized(new UnauthorizedException("Missing key"), request);
    final ProblemDetail forbidden =
        handler.handleForbidden(new ForbiddenException("Denied"), request);

    assertThat(notFound.getStatus()).isEqualTo(404);
    assertThat(notFound.getType()).hasToString("https://poc.renatius.de/problems/not-found");
    assertThat(unauthorized.getStatus()).isEqualTo(401);
    assertThat(unauthorized.getDetail()).isEqualTo("Missing key");
    assertThat(forbidden.getStatus()).isEqualTo(403);
    assertThat(forbidden.getDetail()).isEqualTo("Denied");
  }

  @Test
  void hidesUnexpectedExceptionDetailsAndEnrichesProblemWithTraceId() {
    final var handler = new GlobalRestExceptionHandler();
    final var request = new MockHttpServletRequest("GET", "/api/students");
    MDC.put("traceId", "trace-42");

    try {
      final ProblemDetail problem =
          handler.handleUnexpected(new IllegalStateException("database password"), request);

      assertThat(problem.getStatus()).isEqualTo(500);
      assertThat(problem.getDetail()).isEqualTo("Unexpected server error");
      assertThat(problem.getProperties()).containsEntry("traceId", "trace-42");
    } finally {
      MDC.remove("traceId");
    }
  }

  @Test
  void addsRequestPathToFrameworkGeneratedProblemDetails() {
    final var request = new MockHttpServletRequest("POST", "/api/students");
    final var webRequest = new ServletWebRequest(request);

    final var response =
        new GlobalRestExceptionHandler()
            .handleExceptionInternal(
                new IllegalArgumentException("Invalid body"),
                null,
                new HttpHeaders(),
                HttpStatus.BAD_REQUEST,
                webRequest);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isInstanceOf(ProblemDetail.class);
    assertThat(((ProblemDetail) response.getBody()).getInstance()).hasToString("/api/students");
  }

  @Test
  void preservesExistingProblemDetailsAndIgnoresNonServletRequests() {
    final ProblemDetail original =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Conflict");
    final WebRequest request = mock(WebRequest.class);

    final var response =
        new GlobalRestExceptionHandler()
            .handleExceptionInternal(
                new IllegalStateException("Conflict"),
                original,
                new HttpHeaders(),
                HttpStatus.CONFLICT,
                request);

    assertThat(response.getBody()).isSameAs(original);
  }
}
