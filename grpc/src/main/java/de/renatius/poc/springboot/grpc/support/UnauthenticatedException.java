package de.renatius.poc.springboot.grpc.support;

public class UnauthenticatedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public UnauthenticatedException(final String message) {
    super(message);
  }
}
