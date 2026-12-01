package de.renatius.poc.springboot.grpc.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

class OpenApiConfigTest {

  @Test
  void documentsProtobufMessagesAndRpcMethods() {
    final OpenApiConfig configuration = new OpenApiConfig();
    final OpenAPI openApi = configuration.grpcOpenApi();

    configuration.grpcServicesCustomizer().customise(openApi);

    assertThat(openApi.getInfo().getTitle()).isEqualTo("Academic gRPC API");
    assertThat(openApi.getComponents().getSchemas())
        .containsKeys("Student", "Professor", "Course", "SearchPageRequest");
    assertThat(openApi.getPaths())
        .containsKeys(
            "/de.renatius.poc.springboot.grpc.v1.StudentService/CreateStudent",
            "/de.renatius.poc.springboot.grpc.v1.CourseService/SearchCourses");
    assertThat(openApi.getPaths().get(
            "/de.renatius.poc.springboot.grpc.v1.StudentService/CreateStudent")
        .getPost()
        .getResponses())
        .containsKeys("0 OK", "3 INVALID_ARGUMENT", "16 UNAUTHENTICATED", "13 INTERNAL");
    assertThat(openApi.getTags()).extracting("name").contains("StudentService", "CourseService");
  }
}
