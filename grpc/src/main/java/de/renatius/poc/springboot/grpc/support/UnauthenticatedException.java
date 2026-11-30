package de.renatius.poc.springboot.grpc.support;

public class UnauthenticatedException extends RuntimeException {

  public UnauthenticatedException(final String message) {
    super(message);
  }
}
