package de.renatius.poc.springboot.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

class ApiKeyServletFilterTest {

  @Test
  void shouldContinueWhenApiKeyMatches() throws Exception {
    final var request = new MockHttpServletRequest("GET", "/api/students");
    request.addHeader("X-API-Key", "expected-key");
    final var response = new MockHttpServletResponse();
    final var chain = new MockFilterChain();
    final var filter =
        new ApiKeySecurityConfiguration.ApiKeyServletFilter(
            new ApiKeyProperties("expected-key", List.of()));

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(chain.getRequest()).isSameAs(request);
  }

  @Test
  void shouldRejectMissingApiKeyWithUnauthorizedProblemResponse() throws Exception {
    final var request = new MockHttpServletRequest("GET", "/api/students");
    final var response = new MockHttpServletResponse();
    final var chain = new MockFilterChain();
    final var filter =
        new ApiKeySecurityConfiguration.ApiKeyServletFilter(
            new ApiKeyProperties("expected-key", List.of()));

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentType()).startsWith("application/problem+json");
    assertThat(response.getContentAsString())
        .contains("\"detail\":\"A valid X-API-Key is required\"");
    assertThat(chain.getRequest()).isNull();
  }

  @Test
  void shouldReturnServiceUnavailableWhenApiKeyIsNotConfigured() throws Exception {
    final var request = new MockHttpServletRequest("GET", "/api/students");
    final var response = new MockHttpServletResponse();
    final var chain = new MockFilterChain();
    final var filter =
        new ApiKeySecurityConfiguration.ApiKeyServletFilter(new ApiKeyProperties(" ", List.of()));

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(503);
    assertThat(response.getErrorMessage()).isEqualTo("API key configuration is missing");
    assertThat(chain.getRequest()).isNull();
  }

  @Test
  void shouldBypassApiKeyForOptionsAndActuatorRequests() throws Exception {
    final var filter =
        new ApiKeySecurityConfiguration.ApiKeyServletFilter(new ApiKeyProperties("", List.of()));
    final var optionsRequest = new MockHttpServletRequest("OPTIONS", "/api/students");
    final var optionsResponse = new MockHttpServletResponse();
    final var optionsChain = new MockFilterChain();
    final var actuatorRequest = new MockHttpServletRequest("GET", "/actuator/health");
    final var actuatorResponse = new MockHttpServletResponse();
    final var actuatorChain = new MockFilterChain();

    filter.doFilter(optionsRequest, optionsResponse, optionsChain);
    filter.doFilter(actuatorRequest, actuatorResponse, actuatorChain);

    assertThat(optionsResponse.getStatus()).isEqualTo(200);
    assertThat(optionsChain.getRequest()).isSameAs(optionsRequest);
    assertThat(actuatorResponse.getStatus()).isEqualTo(200);
    assertThat(actuatorChain.getRequest()).isSameAs(actuatorRequest);
  }
}
