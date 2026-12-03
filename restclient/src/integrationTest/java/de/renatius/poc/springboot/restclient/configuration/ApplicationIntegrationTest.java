package de.renatius.poc.springboot.restclient.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ApplicationIntegrationTest {

  @Test
  void startsTheApplicationWithItsProductionConfiguration() {
    new ApplicationContextRunner()
        .withUserConfiguration(Application.class)
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void mainMethodStartsWithoutStartingTheServer() {
    final String[] args =
        new String[] {
            "--spring.main.web-application-type=none",
            "--spring.main.banner-mode=off",
            "--spring.main.register-shutdown-hook=false"
        };

    assertThatCode(() -> Application.main(args)).doesNotThrowAnyException();
  }
}
