package de.renatius.poc.springboot.grpc.config;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.grpc.testsupport.AbstractTestcontainersTest;

import io.grpc.BindableService;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.List;

class OpenApiConfigIntegrationTest extends AbstractTestcontainersTest {

  private final OpenApiConfig configuration;
  private final OpenApiCustomizer grpcServicesCustomizer;

  OpenApiConfigIntegrationTest(
      final List<BindableService> bindableServices,
      final OpenApiConfig configuration,
      final OpenApiCustomizer grpcServicesCustomizer) {
    super(bindableServices);
    this.configuration = configuration;
    this.grpcServicesCustomizer = grpcServicesCustomizer;
  }

  @Test
  void documentsProtobufMessagesAndRpcMethodsInTheRunningApplication() {
    final OpenAPI openApi = configuration.grpcOpenApi();

    grpcServicesCustomizer.customise(openApi);

    assertThat(openApi.getInfo().getTitle()).isEqualTo("Academic gRPC API");
    assertThat(openApi.getComponents().getSchemas())
        .containsKeys("Student", "Professor", "Course", "SearchPageRequest");
    assertThat(openApi.getPaths())
        .containsKeys(
            "/de.renatius.poc.springboot.grpc.v1.StudentService/CreateStudent",
            "/de.renatius.poc.springboot.grpc.v1.CourseService/SearchCourses");
    assertThat(
            openApi
                .getPaths()
                .get("/de.renatius.poc.springboot.grpc.v1.StudentService/CreateStudent")
                .getPost()
                .getResponses())
        .containsKeys("0 OK", "3 INVALID_ARGUMENT", "16 UNAUTHENTICATED", "13 INTERNAL");
    assertThat(openApi.getTags()).extracting("name").contains("StudentService", "CourseService");
  }
}
