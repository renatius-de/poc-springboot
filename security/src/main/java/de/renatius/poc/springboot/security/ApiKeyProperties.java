package de.renatius.poc.springboot.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(String apiKey, @Nullable List<String> corsAllowedOrigins) {
  public ApiKeyProperties {
    Objects.requireNonNull(apiKey, "apiKey must not be null");
    corsAllowedOrigins = corsAllowedOrigins == null ? List.of() : List.copyOf(corsAllowedOrigins);
  }
}
