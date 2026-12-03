package de.renatius.poc.springboot.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.graphql.testsupport.AbstractTestcontainersTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.ResponseError;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.web.servlet.client.MockMvcWebTestClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Transactional
class AcademicControllerIntegrationTest extends AbstractTestcontainersTest {

  private static final String INPUT = "input";
  private static final String FIRST_NAME = "firstName";
  private static final String LAST_NAME = "lastName";
  private static final String PAGE = "page";
  private static final String SIZE = "size";

  private final WebApplicationContext webApplicationContext;
  private final StudentRepository studentRepository;
  private final ProfessorRepository professorRepository;
  private final CourseRepository courseRepository;

  private GraphQlTester graphQlTester;

  AcademicControllerIntegrationTest(
      final WebApplicationContext webApplicationContext,
      final StudentRepository studentRepository,
      final ProfessorRepository professorRepository,
      final CourseRepository courseRepository) {
    this.webApplicationContext = webApplicationContext;
    this.studentRepository = studentRepository;
    this.professorRepository = professorRepository;
    this.courseRepository = courseRepository;
  }

  @BeforeEach
  void setUp() {
    final WebTestClient webTestClient =
        MockMvcWebTestClient.bindToApplicationContext(webApplicationContext).build();
    graphQlTester = HttpGraphQlTester.builder(webTestClient.mutate()).url("/graphql").build();
  }

  @Test
  void shouldCreateQuerySearchUpdateAndDeleteStudent() {
    final String firstName = "Ada-" + UUID.randomUUID();

    final String id =
        graphQlTester
            .document(
                """
                mutation ($input: StudentInput!) {
                createStudent(input: $input) { id firstName lastName }
                }
                """)
            .variable(INPUT, Map.of(FIRST_NAME, firstName, LAST_NAME, "Lovelace"))
            .execute()
            .path("createStudent.id")
            .entity(String.class)
            .get();

    final UUID studentId = UUID.fromString(id);
    assertThat(studentRepository.findById(studentId))
        .get()
        .satisfies(student -> assertThat(student.getFirstName()).isEqualTo(firstName));

    graphQlTester
        .document("query ($id: ID!) { student(id: $id) { id firstName lastName } }")
        .variable("id", id)
        .execute()
        .path("student.lastName")
        .entity(String.class)
        .isEqualTo("Lovelace");

    graphQlTester
        .document(
            """
            query ($firstName: String!, $page: Int!, $size: Int!) {
                students(firstName: $firstName, page: $page, size: $size) {
                    content { id firstName }
                    totalElements page size
                }
            }
            """)
        .variable(FIRST_NAME, firstName)
        .variable(PAGE, 0)
        .variable(SIZE, 5)
        .execute()
        .path("students.content[0].id")
        .entity(String.class)
        .isEqualTo(id);

    graphQlTester
        .document(
            """
            mutation ($id: ID!, $input: StudentInput!) {
                updateStudent(id: $id, input: $input) { id firstName lastName }
                }
            """)
        .variable("id", id)
        .variable(INPUT, Map.of(FIRST_NAME, "Augusta", LAST_NAME, "Lovelace"))
        .execute()
        .path("updateStudent.firstName")
        .entity(String.class)
        .isEqualTo("Augusta");

    assertThat(studentRepository.findById(studentId))
        .get()
        .satisfies(student -> assertThat(student.getFirstName()).isEqualTo("Augusta"));

    graphQlTester
        .document("mutation ($id: ID!) { deleteStudent(id: $id) }")
        .variable("id", id)
        .execute()
        .path("deleteStudent")
        .entity(Boolean.class)
        .isEqualTo(true);

    assertThat(studentRepository.findById(studentId)).isEmpty();
  }

  @Test
  void shouldCreateQuerySearchUpdateAndDeleteProfessor() {
    final String firstName = "Grace-" + UUID.randomUUID();

    final String id =
        graphQlTester
            .document(
                """
                mutation ($input: ProfessorInput!) {
                  createProfessor(input: $input) { id title firstName lastName }
                }
                """)
            .variable(
                INPUT,
                Map.of("title", "Dr.", FIRST_NAME, firstName, LAST_NAME, "Hopper"))
            .execute()
            .path("createProfessor.id")
            .entity(String.class)
            .get();

    final UUID professorId = UUID.fromString(id);
    assertThat(professorRepository.findById(professorId))
        .get()
        .satisfies(professor -> assertThat(professor.getLastName()).isEqualTo("Hopper"));

    graphQlTester
        .document("query ($id: ID!) { professor(id: $id) { id title firstName lastName } }")
        .variable("id", id)
        .execute()
        .path("professor.title")
        .entity(String.class)
        .isEqualTo("Dr.");

    graphQlTester
        .document(
            """
            query ($firstName: String!, $page: Int!, $size: Int!) {
                professors(firstName: $firstName, page: $page, size: $size) {
                    content { id firstName }
                    totalElements page size
                }
            }
            """)
        .variable(FIRST_NAME, firstName)
        .variable(PAGE, 0)
        .variable(SIZE, 5)
        .execute()
        .path("professors.content[0].id")
        .entity(String.class)
        .isEqualTo(id);

    graphQlTester
        .document(
            """
            mutation ($id: ID!, $input: ProfessorInput!) {
                updateProfessor(id: $id, input: $input) { id title firstName lastName }
            }
            """)
        .variable("id", id)
        .variable(
            INPUT,
            Map.of("title", "Prof.", FIRST_NAME, firstName, LAST_NAME, "Hopper"))
        .execute()
        .path("updateProfessor.title")
        .entity(String.class)
        .isEqualTo("Prof.");

    assertThat(professorRepository.findById(professorId))
        .get()
        .satisfies(professor -> assertThat(professor.getTitle()).isEqualTo("Prof."));

    graphQlTester
        .document("mutation ($id: ID!) { deleteProfessor(id: $id) }")
        .variable("id", id)
        .execute()
        .path("deleteProfessor")
        .entity(Boolean.class)
        .isEqualTo(true);

    assertThat(professorRepository.findById(professorId)).isEmpty();
  }

  @Test
  void shouldCreateQuerySearchUpdateAndDeleteCourse() {
    final Professor professor =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Barbara").lastName("Liskov").build());
    final UUID professorId =
        Objects.requireNonNull(professor.getId(), "Expected saved professor to have an ID.");
    final String courseName = "Type Systems-" + UUID.randomUUID();

    final String id =
        graphQlTester
            .document(
                """
                mutation ($input: CourseInput!) {
                    createCourse(input: $input) { id name room professorId }
                }
                """)
            .variable(
                "input",
                Map.of("name", courseName, "room", "A-101", "professorId", professorId.toString()))
            .execute()
            .path("createCourse.id")
            .entity(String.class)
            .get();

    final UUID courseId = UUID.fromString(id);
    final Course course = courseRepository.findById(courseId).orElseThrow();
    assertThat(course.getProfessor()).extracting(Professor::getId).isEqualTo(professorId);

    graphQlTester
        .document("query ($id: ID!) { course(id: $id) { id name room professorId } }")
        .variable("id", id)
        .execute()
        .path("course.professorId")
        .entity(String.class)
        .isEqualTo(professorId.toString());

    graphQlTester
        .document(
            """
            query ($name: String!, $page: Int!, $size: Int!) {
                courses(name: $name, page: $page, size: $size) {
                    content { id name }
                    totalElements page size
                }
            }
            """)
        .variable("name", courseName)
        .variable(PAGE, 0)
        .variable(SIZE, 5)
        .execute()
        .path("courses.content[0].id")
        .entity(String.class)
        .isEqualTo(id);

    graphQlTester
        .document(
            """
            mutation ($id: ID!, $input: CourseInput!) {
                updateCourse(id: $id, input: $input) { id name room professorId }
            }
            """)
        .variable("id", id)
        .variable(
            "input",
            Map.of(
                "name",
                "Advanced " + courseName,
                "room",
                "B-202",
                "professorId",
                professorId.toString()))
        .execute()
        .path("updateCourse.name")
        .entity(String.class)
        .isEqualTo("Advanced " + courseName);

    assertThat(courseRepository.findById(courseId).orElseThrow().getName())
        .isEqualTo("Advanced " + courseName);

    graphQlTester
        .document("mutation ($id: ID!) { deleteCourse(id: $id) }")
        .variable("id", id)
        .execute()
        .path("deleteCourse")
        .entity(Boolean.class)
        .isEqualTo(true);

    assertThat(courseRepository.findById(courseId)).isEmpty();
  }

  @Test
  void shouldReportValidationAndNotFoundErrors() {
    assertThat(
        errorsOf(
            graphQlTester
                .document(
                    """
                    mutation {
                        createStudent(input: { firstName: "", lastName: "Lovelace" }) { id }
                    }
                    """)
                .execute()))
        .hasSize(1);

    assertThat(
        errorsOf(
            graphQlTester
                .document("query ($id: ID!) { student(id: $id) { id } }")
                .variable("id", UUID.randomUUID().toString())
                .execute()))
        .hasSize(1);

    assertThat(
        errorsOf(
            graphQlTester
                .document("query ($id: ID!) { student(id: $id) { id } }")
                .variable("id", "not-a-uuid")
                .execute()))
        .hasSize(1);
  }

  @Test
  void shouldSearchStudentsAndProfessorsByLastName() {
    final String lastName = "Lovelace-" + UUID.randomUUID();
    final var student =
        studentRepository.save(
            Student.builder().firstName("Ada").lastName(lastName).build());
    final var professor =
        professorRepository.save(
            Professor.builder().firstName("Grace").lastName(lastName).build());

    final String foundStudentId =
        graphQlTester
        .document(
            """
            query ($lastName: String!, $page: Int!, $size: Int!) {
                students(lastName: $lastName, page: $page, size: $size) {
                    content { id lastName }
                }
            }
            """)
        .variable(LAST_NAME, lastName)
        .variable(PAGE, 0)
        .variable(SIZE, 5)
        .execute()
        .path("students.content[0].id")
        .entity(String.class)
        .get();
    assertThat(foundStudentId)
        .isEqualTo(
            Objects.requireNonNull(student.getId(), "Expected saved student to have an ID.")
                .toString());

    final String foundProfessorId =
        graphQlTester
        .document(
            """
            query ($lastName: String!, $page: Int!, $size: Int!) {
                professors(lastName: $lastName, page: $page, size: $size) {
                    content { id lastName }
                }
            }
            """)
        .variable(LAST_NAME, lastName)
        .variable(PAGE, 0)
        .variable(SIZE, 5)
        .execute()
        .path("professors.content[0].id")
        .entity(String.class)
        .get();
    assertThat(foundProfessorId)
        .isEqualTo(
            Objects.requireNonNull(professor.getId(), "Expected saved professor to have an ID.")
                .toString());
  }

  private static List<ResponseError> errorsOf(final GraphQlTester.Response response) {
    final List<ResponseError> errors = new ArrayList<>();
    response.errors().satisfy(errors::addAll);
    return errors;
  }
}
