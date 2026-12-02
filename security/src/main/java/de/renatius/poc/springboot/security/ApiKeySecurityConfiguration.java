package de.renatius.poc.springboot.security;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ApiKeyProperties.class)
@ConditionalOnProperty(
    prefix = "app.security",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true)
public class ApiKeySecurityConfiguration {

  @Bean
  public FilterRegistrationBean<ApiKeyServletFilter> apiKeyServletFilter(
      final ApiKeyProperties properties) {
    final var registration = new FilterRegistrationBean<>(new ApiKeyServletFilter(properties));
    registration.setName("apiKeyServletFilter");
    registration.setOrder(-50);
    registration.addUrlPatterns("/*");
    return registration;
  }

  @Bean
  public CorsFilter corsFilter(final ApiKeyProperties properties) {
    final var cors = new CorsConfiguration();
    cors.setAllowedOrigins(properties.corsAllowedOrigins());
    cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    cors.setAllowedHeaders(List.of("X-API-Key", "Content-Type", "Authorization"));
    cors.setAllowCredentials(true);
    final var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return new CorsFilter(source);
  }

  @RequiredArgsConstructor(access = AccessLevel.PACKAGE)
  public static final class ApiKeyServletFilter extends OncePerRequestFilter {

    private final ApiKeyProperties properties;

    @Override
    protected void doFilterInternal(
        final HttpServletRequest request,
        final HttpServletResponse response,
        final FilterChain filterChain)
        throws ServletException, IOException {
      if ("OPTIONS".equalsIgnoreCase(request.getMethod())
          || request.getRequestURI().startsWith("/actuator")) {
        filterChain.doFilter(request, response);
        return;
      }
      final String configuredApiKey = properties.apiKey();
      final String requestApiKey = request.getHeader("X-API-Key");
      if (configuredApiKey == null || configuredApiKey.isBlank()) {
        response.sendError(
            HttpServletResponse.SC_SERVICE_UNAVAILABLE, "API key configuration is missing");
        return;
      }
      if (!Objects.equals(configuredApiKey, requestApiKey)) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response
            .getWriter()
            .write(
                """
                {"type":"https://poc.renatius.de/problems/unauthorized","title":"Unauthorized","status":401,\
                "detail":"A valid X-API-Key is required","instance":"%s","timestamp":"%s"}\
                """
                    .formatted(request.getRequestURI(), Instant.now()));
        return;
      }
      filterChain.doFilter(request, response);
    }
  }
}
