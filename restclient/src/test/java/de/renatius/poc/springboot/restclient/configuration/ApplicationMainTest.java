package de.renatius.poc.springboot.restclient.configuration;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class ApplicationMainTest {

  @Test
  void startsAsNonWebApplicationWhenConfigured() {
    final String[] args =
        new String[] {
            "--spring.main.web-application-type=none",
            "--spring.main.banner-mode=off",
            "--spring.main.register-shutdown-hook=false"
        };

    assertThatCode(() -> Application.main(args)).doesNotThrowAnyException();
  }
}
