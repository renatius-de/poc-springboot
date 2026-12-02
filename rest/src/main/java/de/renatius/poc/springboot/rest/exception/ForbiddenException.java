package de.renatius.poc.springboot.rest.exception;

public class ForbiddenException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ForbiddenException(final String message) {
    super(message);
  }
}
