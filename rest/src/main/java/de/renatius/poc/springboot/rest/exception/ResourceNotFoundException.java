package de.renatius.poc.springboot.rest.exception;

import java.util.UUID;

public class ResourceNotFoundException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ResourceNotFoundException(final String resourceName, final UUID id) {
    super("%s with id '%s' was not found".formatted(resourceName, id));
  }
}
