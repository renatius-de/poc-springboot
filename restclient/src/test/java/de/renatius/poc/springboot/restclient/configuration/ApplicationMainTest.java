package de.renatius.poc.springboot.restclient.configuration;

import org.junit.jupiter.api.Test;

class ApplicationMainTest {

  @Test
  void startsAsNonWebApplicationWhenConfigured() {
    Application.main(
        new String[] {
          "--spring.main.web-application-type=none",
          "--spring.main.banner-mode=off",
          "--spring.main.register-shutdown-hook=false"
        });
  }
}
