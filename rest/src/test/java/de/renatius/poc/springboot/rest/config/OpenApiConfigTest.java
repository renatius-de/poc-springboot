package de.renatius.poc.springboot.rest.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

class OpenApiConfigTest {

  @Test
  void documentsTheAcademicRestApiAndBearerAuthentication() {
    final var openApi = new OpenApiConfig().restOpenApi();

    assertThat(openApi.getInfo().getTitle()).isEqualTo("Academic REST API");
    assertThat(openApi.getInfo().getVersion()).isEqualTo("1.0");
    assertThat(openApi.getComponents().getSecuritySchemes())
        .containsKey("bearerAuth");
    assertThat(openApi.getComponents().getSecuritySchemes().get("bearerAuth").getType())
        .isEqualTo(SecurityScheme.Type.HTTP);
  }
}
