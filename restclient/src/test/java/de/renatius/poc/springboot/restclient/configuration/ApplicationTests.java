package de.renatius.poc.springboot.restclient.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.restclient.assertions.ApplicationClassAssert;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestConstructor.AutowireMode;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@TestConstructor(autowireMode = AutowireMode.ALL)
class ApplicationTests {

  private final ApplicationContext applicationContext;

  ApplicationTests(final ApplicationContext applicationContext) {
    this.applicationContext = applicationContext;
  }

  @Test
  void contextLoads() {
    assertThat(applicationContext).isNotNull();
    ApplicationClassAssert.assertThat(Application.class)
        .isSpringBootApplication()
        .hasStaticMainMethod();
  }
}
