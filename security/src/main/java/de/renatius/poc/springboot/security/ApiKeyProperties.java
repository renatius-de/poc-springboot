package de.renatius.poc.springboot.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(String apiKey, List<String> corsAllowedOrigins) {
  public ApiKeyProperties {
    corsAllowedOrigins = corsAllowedOrigins == null ? List.of() : List.copyOf(corsAllowedOrigins);
  }
}
