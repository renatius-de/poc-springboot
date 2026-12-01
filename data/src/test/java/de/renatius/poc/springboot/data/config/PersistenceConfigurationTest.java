package de.renatius.poc.springboot.data.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

class PersistenceConfigurationTest {

  @Test
  void activatesJpaAndMongoRepositoriesOnlyForTheirProfiles() {
    assertThat(new JpaPersistenceConfig()).isNotNull();
    assertThat(JpaPersistenceConfig.class.getAnnotation(Profile.class).value())
        .containsExactly("postgresql | (!mongodb & !postgresql)");

    assertThat(new MongoPersistenceConfig()).isNotNull();
    assertThat(MongoPersistenceConfig.class.getAnnotation(Profile.class).value())
        .containsExactly("mongodb");
  }

  @Test
  void mapperConfigurationPrototypeReturnsTheOriginalSource() {
    final CentralMapperConfig configuration = new CentralMapperConfig() {};
    final Object source = new Object();

    assertThat(configuration.prototype(source)).isSameAs(source);
  }
}
