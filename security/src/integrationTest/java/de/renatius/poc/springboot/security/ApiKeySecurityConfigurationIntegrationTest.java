package de.renatius.poc.springboot.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Import;
import org.springframework.web.filter.CorsFilter;

class ApiKeySecurityConfigurationIntegrationTest {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(SecurityConfiguration.class)
          .withPropertyValues("app.security.api-key=expected-key");

  @Test
  void loadsApiKeyAndCorsFiltersIntoTheApplicationContext() {
    contextRunner.run(
        context -> {
          assertThat(context).hasNotFailed();
          assertThat(context.getBean(ApiKeyProperties.class).apiKey()).isEqualTo("expected-key");
          assertThat(context.getBean("apiKeyServletFilter", FilterRegistrationBean.class))
              .isNotNull();
          assertThat(context.getBean(CorsFilter.class)).isNotNull();
        });
  }

  @Import(ApiKeySecurityConfiguration.class)
  static class SecurityConfiguration {}
}
