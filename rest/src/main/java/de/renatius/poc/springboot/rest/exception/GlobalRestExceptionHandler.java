package de.renatius.poc.springboot.rest.exception;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import java.net.URI;
import java.time.Instant;

@Slf4j
@RestControllerAdvice
public class GlobalRestExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String TYPE_BASE = "https://poc.renatius.de/problems/";

  @ExceptionHandler(ResourceNotFoundException.class)
  public ProblemDetail handleNotFound(
      final ResourceNotFoundException exception, final HttpServletRequest request) {
    log.warn("Resource not found: {}", exception.getMessage());
    return problem(
        HttpStatus.NOT_FOUND,
        "Resource not found",
        "not-found",
        exception.getMessage() == null ? "Resource not found" : exception.getMessage(),
        request.getRequestURI());
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    ConstraintViolationException.class,
    DataIntegrityViolationException.class
  })
  ProblemDetail handleBadRequest(final Exception exception, final HttpServletRequest request) {
    final String detail = badRequestDetail(exception);
    log.warn("Bad request ({}): {}", exception.getClass().getSimpleName(), detail);
    log.debug("Bad request stack trace", exception);
    return problem(
        HttpStatus.BAD_REQUEST, "Bad request", "bad-request", detail, request.getRequestURI());
  }

  @ExceptionHandler(UnauthorizedException.class)
  public ProblemDetail handleUnauthorized(
      final UnauthorizedException exception, final HttpServletRequest request) {
    log.warn("Unauthorized: {}", exception.getMessage());
    return problem(
        HttpStatus.UNAUTHORIZED,
        "Unauthorized",
        "unauthorized",
        exception.getMessage() == null ? "Unauthorized" : exception.getMessage(),
        request.getRequestURI());
  }

  @ExceptionHandler(ForbiddenException.class)
  public ProblemDetail handleForbidden(
      final ForbiddenException exception, final HttpServletRequest request) {
    log.warn("Forbidden: {}", exception.getMessage());
    return problem(
        HttpStatus.FORBIDDEN,
        "Forbidden",
        "forbidden",
        exception.getMessage() == null ? "Forbidden" : exception.getMessage(),
        request.getRequestURI());
  }

  @ExceptionHandler(Exception.class)
  public ProblemDetail handleUnexpected(
      final Exception exception, final HttpServletRequest request) {
    log.error("Unexpected error", exception);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Internal server error",
        "internal-error",
        "Unexpected server error",
        request.getRequestURI());
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      final Exception exception,
      final @Nullable Object body,
      final HttpHeaders headers,
      final HttpStatusCode statusCode,
      final WebRequest request) {
    final ProblemDetail problem =
        body instanceof final ProblemDetail existing
            ? existing
            : ProblemDetail.forStatusAndDetail(statusCode, exception.getMessage());
    if (request instanceof final ServletWebRequest web && problem.getInstance() == null) {
      problem.setInstance(URI.create(web.getRequest().getRequestURI()));
    }
    enrich(problem);
    return ResponseEntity.status(statusCode).headers(headers).body(problem);
  }

  private static ProblemDetail problem(
      final HttpStatus status,
      final String title,
      final String typeSuffix,
      final String detail,
      final String path) {
    final ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    problem.setType(URI.create(TYPE_BASE + typeSuffix));
    problem.setInstance(URI.create(path));
    enrich(problem);
    return problem;
  }

  private static String badRequestDetail(final Exception exception) {
    if (exception instanceof DataIntegrityViolationException) {
      return "Request violates a data constraint";
    }
    return exception != null && exception.getMessage() != null
        ? exception.getMessage()
        : "The request is invalid";
  }

  private static void enrich(final ProblemDetail problem) {
    problem.setProperty("timestamp", Instant.now().toString());
    final String traceId = MDC.get("traceId");
    if (traceId != null) {
      problem.setProperty("traceId", traceId);
    }
  }
}
