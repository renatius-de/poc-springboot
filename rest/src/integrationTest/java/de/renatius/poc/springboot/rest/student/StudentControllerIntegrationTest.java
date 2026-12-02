package de.renatius.poc.springboot.rest.student;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.rest.testsupport.AbstractTestcontainersTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import java.util.Objects;
import java.util.UUID;

class StudentControllerIntegrationTest extends AbstractTestcontainersTest {

  private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
  private final StudentRepository studentRepository;

  StudentControllerIntegrationTest(
      final WebApplicationContext webApplicationContext,
      final StudentRepository studentRepository) {
    super(webApplicationContext);
    this.studentRepository = studentRepository;
  }

  @Test
  void shouldCreateAndGetStudent() throws Exception {
    final StudentDto request = new StudentDto(null, "Ada", "Lovelace");

    final MvcResult createResult =
        mockMvc
            .perform(
                post("/api/students")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", Matchers.matchesPattern(".*/api/students/.+")))
            .andExpect(jsonPath("$.firstName").value("Ada"))
            .andExpect(jsonPath("$.lastName").value("Lovelace"))
            .andReturn();

    final String location =
        Objects.requireNonNull(
            createResult.getResponse().getHeader("Location"),
            "Expected create response to include a Location header.");
    assertThat(location).isNotBlank();
    final UUID id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));

    mockMvc
        .perform(get("/api/students/{id}", id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id.toString()))
        .andExpect(jsonPath("$.firstName").value("Ada"))
        .andExpect(jsonPath("$.lastName").value("Lovelace"));
  }

  @Test
  void shouldUpdateStudent() throws Exception {
    final Student existing =
        studentRepository.save(Student.builder().firstName("Alan").lastName("Turing").build());
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved student to have an ID.");

    final StudentDto update = new StudentDto(existingId, "Alan Mathison", "Turing");

    mockMvc
        .perform(
            put("/api/students/{id}", existingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(existingId.toString()))
        .andExpect(jsonPath("$.firstName").value("Alan Mathison"))
        .andExpect(jsonPath("$.lastName").value("Turing"));
  }

  @Test
  void shouldReturnBadRequestWhenUpdateBodyIdMismatchesPathId() throws Exception {
    final Student existing =
        studentRepository.save(Student.builder().firstName("Alan").lastName("Turing").build());
    final StudentDto update = new StudentDto(UUID.randomUUID(), "Alan", "Turing");

    mockMvc
        .perform(
            put("/api/students/{id}", existing.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void shouldDeleteStudent() throws Exception {
    final Student existing =
        studentRepository.save(Student.builder().firstName("Grace").lastName("Hopper").build());
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved student to have an ID.");

    mockMvc.perform(delete("/api/students/{id}", existingId)).andExpect(status().isNoContent());
  }

  @Test
  void shouldSearchStudentsWithPaging() throws Exception {
    studentRepository.save(Student.builder().firstName("Ada").lastName("Lovelace").build());
    studentRepository.save(Student.builder().firstName("Alan").lastName("Turing").build());

    mockMvc
        .perform(
            get("/api/students/search")
                .param("first_name", "al")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].firstName").value("Alan"))
        .andExpect(jsonPath("$.size").value(10))
        .andExpect(jsonPath("$.number").value(0));
  }

  @Test
  void shouldReturnProblemDetailForBadRequestAndNotFound() throws Exception {
    final StudentDto invalid = new StudentDto(null, "", "Lovelace");

    mockMvc
        .perform(
            post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());

    mockMvc
        .perform(get("/api/students/{id}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").exists());
  }
}
