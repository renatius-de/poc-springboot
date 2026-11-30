package de.renatius.poc.springboot.grpc.support;

public class PermissionDeniedException extends RuntimeException {

  public PermissionDeniedException(final String message) {
    super(message);
  }
}
