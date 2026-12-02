package de.renatius.poc.springboot.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class ApiKeySecurityFilterIntegrationTest {

  @Test
  void applicationFilterAllowsMatchingKeysAndRejectsMismatches() throws Exception {
    new ApplicationContextRunner()
        .withUserConfiguration(ApiKeySecurityConfiguration.class)
        .withPropertyValues("app.security.api-key=expected-key")
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              final FilterRegistrationBean<?> registration =
                  context.getBean("apiKeyServletFilter", FilterRegistrationBean.class);
              final var request = new MockHttpServletRequest("GET", "/api/students");
              request.addHeader("X-API-Key", "expected-key");
              final var response = new MockHttpServletResponse();
              final var chain = new MockFilterChain();

              registration.getFilter().doFilter(request, response, chain);

              assertThat(response.getStatus()).isEqualTo(200);
              assertThat(chain.getRequest()).isSameAs(request);
            });
  }

  @Test
  void applicationFilterRejectsMismatchedKeys() throws Exception {
    new ApplicationContextRunner()
        .withUserConfiguration(ApiKeySecurityConfiguration.class)
        .withPropertyValues("app.security.api-key=expected-key")
        .run(
            context -> {
              final FilterRegistrationBean<?> registration =
                  context.getBean("apiKeyServletFilter", FilterRegistrationBean.class);
              final var request = new MockHttpServletRequest("GET", "/api/students");
              request.addHeader("X-API-Key", "wrong-key");
              final var response = new MockHttpServletResponse();

              registration.getFilter().doFilter(request, response, new MockFilterChain());

              assertThat(response.getStatus()).isEqualTo(401);
              assertThat(response.getContentAsString())
                  .contains("\"detail\":\"A valid X-API-Key is required\"");
            });
  }

  @Test
  void corsFilterAllowsConfiguredClientOrigin() throws Exception {
    new ApplicationContextRunner()
        .withUserConfiguration(ApiKeySecurityConfiguration.class)
        .withPropertyValues(
            "app.security.api-key=expected-key",
            "app.security.cors-allowed-origins[0]=https://client.example")
        .run(
            context -> {
              final CorsFilter filter = context.getBean(CorsFilter.class);
              final var request = new MockHttpServletRequest("OPTIONS", "/api/students");
              request.addHeader("Origin", "https://client.example");
              request.addHeader("Access-Control-Request-Method", "GET");
              final var response = new MockHttpServletResponse();

              filter.doFilter(request, response, new MockFilterChain());

              assertThat(response.getHeader("Access-Control-Allow-Origin"))
                  .isEqualTo("https://client.example");
              assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
            });
  }

  @Test
  void grpcInterceptorAllowsMatchingKeyAndRejectsMissingKey() {
    final ApiKeyGrpcInterceptor interceptor =
        new ApiKeyGrpcInterceptor(new ApiKeyProperties("expected-key", null));
    final ServerCall<String, String> call = mock();
    final ServerCallHandler<String, String> next = mock();
    final Metadata authorizedHeaders = new Metadata();
    authorizedHeaders.put(
        Metadata.Key.of("X-API-Key", Metadata.ASCII_STRING_MARSHALLER), "expected-key");
    final ServerCall.Listener<String> listener = new ServerCall.Listener<>() {};
    when(next.startCall(call, authorizedHeaders)).thenReturn(listener);

    assertThat(interceptor.interceptCall(call, authorizedHeaders, next)).isSameAs(listener);
    verify(next).startCall(call, authorizedHeaders);

    final Metadata missingHeaders = new Metadata();
    final ServerCall.Listener<String> rejected =
        interceptor.interceptCall(call, missingHeaders, next);

    assertThat(rejected).isNotNull();
    verify(call)
        .close(
            argThat(status -> status.getCode() == Status.Code.UNAUTHENTICATED),
            any(Metadata.class));
  }
}
