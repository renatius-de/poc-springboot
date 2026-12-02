package de.renatius.poc.springboot.rest.exception;

public class UnauthorizedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public UnauthorizedException(final String message) {
    super(message);
  }
}
