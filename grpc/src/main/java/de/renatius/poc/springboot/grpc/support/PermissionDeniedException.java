package de.renatius.poc.springboot.grpc.support;

public class PermissionDeniedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public PermissionDeniedException(final String message) {
    super(message);
  }
}
