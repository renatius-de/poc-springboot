package de.renatius.poc.springboot.security;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(String apiKey, @Nullable List<String> corsAllowedOrigins) {
  public ApiKeyProperties {
    Objects.requireNonNull(apiKey, "apiKey must not be null");
    corsAllowedOrigins = corsAllowedOrigins == null ? List.of() : List.copyOf(corsAllowedOrigins);
  }
}
