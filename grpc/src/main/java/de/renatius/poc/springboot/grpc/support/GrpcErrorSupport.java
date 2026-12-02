package de.renatius.poc.springboot.grpc.support;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
public final class GrpcErrorSupport {

  private GrpcErrorSupport() {}

  public static String requireText(final String value, final String field) {
    if (value == null || value.isBlank()) {
      throw invalidArgument(field + " must not be blank");
    }
    return value;
  }

  public static UUID parseUuid(final String value, final String field) {
    final String source = requireText(value, field);
    try {
      return UUID.fromString(source);
    } catch (final IllegalArgumentException _) {
      throw invalidArgument(field + " must be a valid UUID");
    }
  }

  public static StatusRuntimeException invalidArgument(final String detail) {
    return Status.INVALID_ARGUMENT.withDescription(detail).asRuntimeException();
  }

  public static StatusRuntimeException notFound(final String resource, final UUID id) {
    return Status.NOT_FOUND
        .withDescription("%s '%s' not found".formatted(resource, id))
        .asRuntimeException();
  }

  public static <T> void execute(final StreamObserver<T> observer, final Supplier<T> supplier) {
    try {
      final T response = supplier.get();
      observer.onNext(response);
      observer.onCompleted();
    } catch (final Exception exception) { // NOPMD - gRPC boundary must map every failure to a status
      final Status status = GrpcExceptionMapper.toStatus(exception);
      if (status.getCode() == Status.Code.INTERNAL) {
        log.error("Unexpected error while handling gRPC call", exception);
      } else {
        log.warn("gRPC call failed with status {}: {}", status.getCode(), status.getDescription());
      }
      observer.onError(GrpcExceptionMapper.toException(exception));
    }
  }
}
