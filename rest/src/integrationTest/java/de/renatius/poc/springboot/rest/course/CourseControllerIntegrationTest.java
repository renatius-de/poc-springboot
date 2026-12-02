package de.renatius.poc.springboot.rest.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.rest.testsupport.AbstractTestcontainersTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import java.util.Objects;
import java.util.UUID;

class CourseControllerIntegrationTest extends AbstractTestcontainersTest {

  private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
  private final CourseRepository courseRepository;
  private final ProfessorRepository professorRepository;

  CourseControllerIntegrationTest(
      final WebApplicationContext webApplicationContext,
      final CourseRepository courseRepository,
      final ProfessorRepository professorRepository) {
    super(webApplicationContext);
    this.courseRepository = courseRepository;
    this.professorRepository = professorRepository;
  }

  @Test
  void shouldCreateAndGetCourse() throws Exception {
    final Professor professor =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Ada").lastName("Lovelace").build());
    final UUID professorId =
        Objects.requireNonNull(professor.getId(), "Expected saved professor to have an ID.");
    final CourseDto request = new CourseDto(null, "Distributed Systems", "A-101", professorId);

    final MvcResult createResult =
        mockMvc
            .perform(
                post("/api/courses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", Matchers.matchesPattern(".*/api/courses/.+")))
            .andExpect(jsonPath("$.name").value("Distributed Systems"))
            .andExpect(jsonPath("$.room").value("A-101"))
            .andExpect(jsonPath("$.professorId").value(professorId.toString()))
            .andReturn();

    final String location =
        Objects.requireNonNull(
            createResult.getResponse().getHeader("Location"),
            "Expected create response to include a Location header.");
    assertThat(location).isNotBlank();
    final UUID id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));

    mockMvc
        .perform(get("/api/courses/{id}", id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id.toString()))
        .andExpect(jsonPath("$.name").value("Distributed Systems"))
        .andExpect(jsonPath("$.room").value("A-101"))
        .andExpect(jsonPath("$.professorId").value(professorId.toString()));
  }

  @Test
  void shouldUpdateCourse() throws Exception {
    final Professor professor =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Alan").lastName("Turing").build());
    Course existing =
        courseRepository.save(Course.builder().name("Algorithms").room("B-202").build());
    existing.setProfessor(professor);
    existing = courseRepository.save(existing);
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved course to have an ID.");
    final UUID professorId =
        Objects.requireNonNull(professor.getId(), "Expected saved professor to have an ID.");

    final CourseDto update = new CourseDto(existingId, "Advanced Algorithms", "C-303", professorId);

    mockMvc
        .perform(
            put("/api/courses/{id}", existingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(existingId.toString()))
        .andExpect(jsonPath("$.name").value("Advanced Algorithms"))
        .andExpect(jsonPath("$.room").value("C-303"))
        .andExpect(jsonPath("$.professorId").value(professorId.toString()));
  }

  @Test
  void shouldReturnBadRequestWhenUpdateBodyIdMismatchesPathId() throws Exception {
    final Professor professor =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Alan").lastName("Turing").build());
    final Course existing =
        courseRepository.save(Course.builder().name("Algorithms").room("B-202").build());
    final CourseDto update =
        new CourseDto(UUID.randomUUID(), "Algorithms", "B-202", professor.getId());

    mockMvc
        .perform(
            put("/api/courses/{id}", existing.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void shouldDeleteCourse() throws Exception {
    final Course existing =
        courseRepository.save(Course.builder().name("Compilers").room("D-404").build());
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved course to have an ID.");

    mockMvc.perform(delete("/api/courses/{id}", existingId)).andExpect(status().isNoContent());

    assertThat(courseRepository.findById(existingId)).isEmpty();
  }

  @Test
  void shouldSearchCoursesWithPaging() throws Exception {
    courseRepository.save(Course.builder().name("Distributed Systems").room("A-101").build());
    courseRepository.save(Course.builder().name("Operating Systems").room("B-202").build());

    mockMvc
        .perform(
            get("/api/courses/search")
                .param("name", "systems")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.size").value(10))
        .andExpect(jsonPath("$.number").value(0));
  }

  @Test
  void shouldTreatLikeWildcardsAsLiteralSearchText() throws Exception {
    courseRepository.save(Course.builder().name("Course_100%_One").build());
    courseRepository.save(Course.builder().name("CourseX100XOne").build());

    mockMvc
        .perform(get("/api/courses/search").param("name", "%"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].name").value("Course_100%_One"));

    mockMvc
        .perform(get("/api/courses/search").param("name", "_"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].name").value("Course_100%_One"));
  }

  @Test
  void shouldReturnProblemDetailForBadRequestAndNotFound() throws Exception {
    final CourseDto invalid = new CourseDto(null, "", "A-101", UUID.randomUUID());

    mockMvc
        .perform(
            post("/api/courses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());

    mockMvc
        .perform(get("/api/courses/{id}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void shouldReturnBadRequestForUnknownProfessorId() throws Exception {
    final CourseDto request = new CourseDto(null, "Networks", "N-101", UUID.randomUUID());

    mockMvc
        .perform(
            post("/api/courses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void shouldReturnBadRequestForUnknownProfessorIdOnUpdate() throws Exception {
    final Professor professor =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Ada").lastName("Lovelace").build());
    Course existing =
        courseRepository.save(Course.builder().name("Databases").room("R-202").build());
    existing.setProfessor(professor);
    existing = courseRepository.save(existing);

    final CourseDto update =
        new CourseDto(existing.getId(), "Databases", "R-202", UUID.randomUUID());

    mockMvc
        .perform(
            put("/api/courses/{id}", existing.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());
  }
}
