package de.renatius.poc.springboot.rest.exception;

public class ForbiddenException extends RuntimeException {

  public ForbiddenException(final String message) {
    super(message);
  }
}
