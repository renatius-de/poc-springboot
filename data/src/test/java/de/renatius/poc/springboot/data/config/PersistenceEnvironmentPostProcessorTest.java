package de.renatius.poc.springboot.data.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

class PersistenceEnvironmentPostProcessorTest {

  private static final String AUTOCONFIGURE_EXCLUDE = "spring.autoconfigure.exclude";

  private final PersistenceEnvironmentPostProcessor processor =
      new PersistenceEnvironmentPostProcessor();

  @Test
  void defaultsToPostgresqlAndPreservesConfiguredExclusions() {
    final MockEnvironment environment =
        new MockEnvironment().withProperty(AUTOCONFIGURE_EXCLUDE, " custom.Exclude, ");

    processor.postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty(AUTOCONFIGURE_EXCLUDE))
        .contains(
            "org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration",
            "custom.Exclude");
    assertThat(processor.getOrder()).isEqualTo(Integer.MIN_VALUE + 20);
  }

  @Test
  void excludesRelationalPersistenceForMongoProfile() {
    final MockEnvironment environment = new MockEnvironment();
    environment.setActiveProfiles("mongodb");

    processor.postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty(AUTOCONFIGURE_EXCLUDE))
        .contains(
            "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration");
  }

  @Test
  void leavesExclusionsUntouchedWhenBothPersistenceProfilesAreActive() {
    final MockEnvironment environment =
        new MockEnvironment().withProperty(AUTOCONFIGURE_EXCLUDE, "custom.Exclude");
    environment.setActiveProfiles("postgresql", "mongodb");

    processor.postProcessEnvironment(environment, new SpringApplication());

    assertThat(environment.getProperty("spring.autoconfigure.exclude"))
        .isEqualTo("custom.Exclude");
  }
}
