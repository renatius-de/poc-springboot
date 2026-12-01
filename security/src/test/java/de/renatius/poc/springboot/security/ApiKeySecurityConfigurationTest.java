package de.renatius.poc.springboot.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

class ApiKeySecurityConfigurationTest {

  private final ApiKeySecurityConfiguration configuration = new ApiKeySecurityConfiguration();

  @Test
  void registersApiKeyFilterForEveryRequestAtConfiguredOrder() {
    final var registration =
        configuration.apiKeyServletFilter(new ApiKeyProperties("secret", List.of()));

    assertThat(registration.getFilter())
        .isInstanceOf(ApiKeySecurityConfiguration.ApiKeyServletFilter.class);
    assertThat(registration.getOrder()).isEqualTo(-50);
    assertThat(registration.getUrlPatterns()).containsExactly("/*");
  }

  @Test
  void allowsConfiguredOriginsAndCredentialsThroughCorsFilter() throws Exception {
    final var filter =
        configuration.corsFilter(
            new ApiKeyProperties("secret", List.of("https://client.example")));
    final var request = new MockHttpServletRequest("OPTIONS", "/api/students");
    request.addHeader("Origin", "https://client.example");
    request.addHeader("Access-Control-Request-Method", "GET");
    request.addHeader("Access-Control-Request-Headers", "X-API-Key");
    final var response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getHeader("Access-Control-Allow-Origin"))
        .isEqualTo("https://client.example");
    assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
    assertThat(response.getHeader("Access-Control-Allow-Methods")).contains("GET");
    assertThat(response.getHeader("Access-Control-Allow-Headers")).contains("X-API-Key");
  }
}
