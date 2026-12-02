package de.renatius.poc.springboot.rest.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.rest.course.CourseRestMapper;
import de.renatius.poc.springboot.rest.professor.ProfessorRestMapper;
import de.renatius.poc.springboot.rest.student.StudentRestMapper;
import de.renatius.poc.springboot.rest.testsupport.AbstractTestcontainersTest;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import jakarta.validation.ConstraintViolationException;

import java.util.Set;
import java.util.UUID;

class RestModuleCoverageIntegrationTest extends AbstractTestcontainersTest {

  private final CourseRestMapper courseMapper;
  private final ProfessorRestMapper professorMapper;
  private final StudentRestMapper studentMapper;

  RestModuleCoverageIntegrationTest(
      final WebApplicationContext webApplicationContext,
      final CourseRestMapper courseMapper,
      final ProfessorRestMapper professorMapper,
      final StudentRestMapper studentMapper) {
    super(webApplicationContext);
    this.courseMapper = courseMapper;
    this.professorMapper = professorMapper;
    this.studentMapper = studentMapper;
  }

  @Test
  void mapsMissingAndPresentAcademicEntities() {
    final UUID id = UUID.randomUUID();
    assertThat(studentMapper.toDto(null)).isEqualTo(new StudentDto(null, "", ""));
    assertThat(professorMapper.toDto(null)).isEqualTo(new ProfessorDto(null, null, "", ""));
    assertThat(courseMapper.toDto(null)).isEqualTo(new CourseDto(null, "", null, null));
    assertThat(studentMapper.toDto(new Student())).isEqualTo(new StudentDto(null, "", ""));
    assertThat(professorMapper.toDto(new Professor()))
        .isEqualTo(new ProfessorDto(null, null, "", ""));
    assertThat(courseMapper.toDto(new Course())).isEqualTo(new CourseDto(null, "", null, null));

    assertThat(studentMapper.toEntityForCreate(null)).isNull();
    assertThat(studentMapper.toEntityForUpdate(null, null)).isNull();
    assertThat(
            studentMapper.toEntityForUpdate(null, new StudentDto(null, "Ada", "Lovelace")).getId())
        .isNull();
    assertThat(
            studentMapper
                    .toEntityForUpdate(id, new StudentDto(null, "Ada", "Lovelace"))
                    .getId())
                .isEqualTo(id);

    assertThat(professorMapper.toEntityForCreate(null)).isNull();
    assertThat(professorMapper.toEntityForUpdate(null, null)).isNull();
    assertThat(
            professorMapper.toEntityForUpdate(
                    id, new ProfessorDto(null, "Dr.", "Ada", "Lovelace"))
                .getId())
        .isEqualTo(id);

    assertThat(courseMapper.toEntityForCreate(null)).isNull();
    assertThat(courseMapper.toEntityForUpdate(null, null)).isNull();
    assertThat(
            courseMapper.toEntityForUpdate(
                    id, new CourseDto(null, "Algorithms", "A-1", id))
                .getProfessor()
                .getId())
        .isEqualTo(id);
    assertThat(
            courseMapper
                .toEntityForCreate(new CourseDto(null, "Algorithms", null, null))
                .getProfessor())
        .isNull();
  }

  @Test
  void mapsRestExceptionsToProblemDetails() {
    final GlobalRestExceptionHandler handler = new GlobalRestExceptionHandler();
    final MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/api/students/example");

    assertThat(
            handler
                .handleNotFound(new ResourceNotFoundException("Student", UUID.randomUUID()), request)
                .getStatus())
        .isEqualTo(404);
    assertThat(handler.handleUnauthorized(new UnauthorizedException(null), request).getDetail())
        .isEqualTo("Unauthorized");
    assertThat(handler.handleForbidden(new ForbiddenException(null), request).getDetail())
        .isEqualTo("Forbidden");
    assertThat(
            handler
                .handleUnexpected(new IllegalStateException("private detail"), request)
                .getDetail())
        .isEqualTo("Unexpected server error");
    assertThat(
            handler
                .handleBadRequest(
                    new DataIntegrityViolationException("database constraint"), request)
                .getDetail())
        .isEqualTo("Request violates a data constraint");
    assertThat(
            handler
                .handleBadRequest(
                    new ConstraintViolationException(null, Set.of()), request)
                .getDetail())
        .isEqualTo("The request is invalid");

    final ProblemDetail existing =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Conflict");
    final WebRequest nonServletRequest = mock(WebRequest.class);
    assertThat(
            handler.handleExceptionInternal(
                new IllegalStateException("Conflict"),
                existing,
                new HttpHeaders(),
                HttpStatus.CONFLICT,
                nonServletRequest)
                .getBody())
        .isSameAs(existing);

    MDC.put("traceId", "rest-it-trace");
    try {
      final MockHttpServletRequest servletRequest =
          new MockHttpServletRequest("POST", "/api/students");
      final ProblemDetail generated =
          (ProblemDetail)
              handler
                  .handleExceptionInternal(
                      new IllegalArgumentException("Invalid body"),
                      null,
                      new HttpHeaders(),
                      HttpStatus.BAD_REQUEST,
                      new ServletWebRequest(servletRequest))
                  .getBody();
      assertThat(generated.getInstance()).hasToString("/api/students");
      assertThat(generated.getProperties()).containsEntry("traceId", "rest-it-trace");
    } finally {
      MDC.remove("traceId");
    }
  }
}
