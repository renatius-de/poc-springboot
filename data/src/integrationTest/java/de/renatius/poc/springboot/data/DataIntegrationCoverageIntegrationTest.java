package de.renatius.poc.springboot.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.config.PersistenceEnvironmentPostProcessor;
import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.mapper.CourseMapper;
import de.renatius.poc.springboot.data.mapper.ProfessorMapper;
import de.renatius.poc.springboot.data.mapper.StudentMapper;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.data.specification.SearchSpecifications;
import de.renatius.poc.springboot.data.tracing.WithSpanAspect;
import de.renatius.poc.springboot.testsupport.AbstractPostgresMongoTestcontainersTest;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.Ordered;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@SpringBootTest(classes = TestDataApplication.class)
@Transactional
class DataIntegrationCoverageIntegrationTest extends AbstractPostgresMongoTestcontainersTest {

  @Autowired private StudentRepository studentRepository;
  @Autowired private CourseMapper courseMapper;
  @Autowired private ProfessorMapper professorMapper;
  @Autowired private StudentMapper studentMapper;

  @Test
  void searchesPersistedStudentsUsingEscapedCaseInsensitivePatterns() {
    studentRepository.saveAll(
        List.of(
            Student.builder().firstName("Ada%_\\").lastName("Lovelace").build(),
            Student.builder().firstName("AdaXX").lastName("Lovelace").build()));

    assertThat(studentRepository.findAll(SearchSpecifications.likeIgnoreCase("firstName", "ADA%_\\"))
            .stream()
            .map(Student::getFirstName))
        .containsExactly("Ada%_\\");
    assertThat(SearchSpecifications.likeIgnoreCase("firstName", null)).isNull();
    assertThat(SearchSpecifications.likeIgnoreCase("firstName", "  ")).isNull();
  }

  @Test
  void mapsPersistedAndMissingAcademicEntities() {
    final UUID id = UUID.randomUUID();
    final Student student = Student.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    final Professor professor =
        Professor.builder().id(id).title("Dr.").firstName("Grace").lastName("Hopper").build();
    final Course course =
        Course.builder().id(id).name("Compilers").room("A-1").professor(professor).build();

    assertThat(studentMapper.toDto(student)).isEqualTo(new StudentDto(id, "Ada", "Lovelace"));
    assertThat(professorMapper.toDto(professor))
        .isEqualTo(new ProfessorDto(id, "Dr.", "Grace", "Hopper"));
    assertThat(courseMapper.toDto(course)).isEqualTo(new CourseDto(id, "Compilers", "A-1", id));
    assertThat(studentMapper.toDto(null)).isEqualTo(new StudentDto(null, "", ""));
    assertThat(professorMapper.toDto(null)).isEqualTo(new ProfessorDto(null, null, "", ""));
    assertThat(courseMapper.toDto(null)).isEqualTo(new CourseDto(null, "", null, null));
    assertThat(studentMapper.toDto(Student.builder().firstName(null).lastName(null).build()))
        .isEqualTo(new StudentDto(null, "", ""));
    assertThat(
            professorMapper.toDto(
                Professor.builder().title("Dr.").firstName(null).lastName(null).build()))
        .isEqualTo(new ProfessorDto(null, "Dr.", "", ""));
    assertThat(courseMapper.toDto(Course.builder().name(null).build()))
        .isEqualTo(new CourseDto(null, "", null, null));
    assertThat(studentMapper.toEntity(null)).isNull();
    assertThat(professorMapper.toEntity(null)).isNull();
    assertThat(courseMapper.toEntity(null)).isNull();
    assertThat(courseMapper.toEntity(new CourseDto(null, "Algorithms", null, null)).getProfessor())
        .isNull();
  }

  @Test
  void comparesEntitiesByPersistentIdentity() {
    final UUID id = UUID.randomUUID();
    final Student student = Student.builder().build();
    final Course course = Course.builder().build();
    final Professor professor = Professor.builder().build();

    assertThat(student.equals(student)).isTrue();
    assertThat(student.equals(new Student())).isFalse();
    assertThat(student.equals(new Object())).isFalse();
    assertThat(course.equals(course)).isTrue();
    assertThat(course.equals(new Course())).isFalse();
    assertThat(course.equals(new Object())).isFalse();
    assertThat(professor.equals(professor)).isTrue();
    assertThat(professor.equals(new Professor())).isFalse();
    assertThat(professor.equals(new Object())).isFalse();
    assertThat(student.hashCode()).isEqualTo(Student.class.hashCode());
    assertThat(course.hashCode()).isEqualTo(Course.class.hashCode());
    assertThat(professor.hashCode()).isEqualTo(Professor.class.hashCode());

    student.setId(id);
    course.setId(id);
    professor.setId(id);
    assertThat(student).isEqualTo(Student.builder().id(id).build());
    assertThat(course).isEqualTo(Course.builder().id(id).build());
    assertThat(professor).isEqualTo(Professor.builder().id(id).build());
  }

  @Test
  void maintainsBidirectionalEntityAssociationsAcrossChanges() {
    final Professor firstProfessor =
        Professor.builder().firstName("Ada").lastName("Lovelace").build();
    final Professor secondProfessor =
        Professor.builder().firstName("Grace").lastName("Hopper").build();
    final Course course = Course.builder().name("Compilers").build();
    final Student student = Student.builder().firstName("Alan").lastName("Turing").build();

    firstProfessor.addCourse(course);
    firstProfessor.addCourse(course);
    secondProfessor.addCourse(course);
    course.addStudent(student);
    course.addStudent(student);

    assertThat(firstProfessor.getCourses()).isEmpty();
    assertThat(secondProfessor.getCourses()).containsExactly(course);
    assertThat(student.getCourses()).containsExactly(course);
    assertThat(course.getStudents()).containsExactly(student);

    secondProfessor.removeCourse(course);
    course.removeStudent(student);

    assertThat(course.getProfessor()).isNull();
    assertThat(course.getStudents()).isEmpty();
    assertThat(student.getCourses()).isEmpty();
  }

  @Test
  void appliesPersistenceExclusionsForActiveProfiles() {
    final PersistenceEnvironmentPostProcessor processor =
        new PersistenceEnvironmentPostProcessor();
    final MockEnvironment defaultEnvironment =
        new MockEnvironment().withProperty("spring.autoconfigure.exclude", " custom.Exclude, ");

    processor.postProcessEnvironment(defaultEnvironment, new SpringApplication());

    assertThat(defaultEnvironment.getProperty("spring.autoconfigure.exclude"))
        .contains("MongoAutoConfiguration", "custom.Exclude");
    assertThat(processor.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 20);

    final MockEnvironment mongoEnvironment = new MockEnvironment();
    mongoEnvironment.setActiveProfiles("mongodb");
    processor.postProcessEnvironment(mongoEnvironment, new SpringApplication());
    assertThat(mongoEnvironment.getProperty("spring.autoconfigure.exclude"))
        .contains("DataSourceAutoConfiguration", "FlywayAutoConfiguration");

    final MockEnvironment combinedEnvironment =
        new MockEnvironment().withProperty("spring.autoconfigure.exclude", "custom.Exclude");
    combinedEnvironment.setActiveProfiles("postgresql", "mongodb");
    processor.postProcessEnvironment(combinedEnvironment, new SpringApplication());
    assertThat(combinedEnvironment.getProperty("spring.autoconfigure.exclude"))
        .isEqualTo("custom.Exclude");
  }

  @Test
  void preservesTheOriginalObjectInMapperConfiguration() {
    final CentralMapperConfig configuration = new CentralMapperConfig() {};
    final Object source = new Object();

    assertThat(configuration.prototype(source)).isSameAs(source);
  }

  @Test
  void runsWithSpanAnnotatedMethods() throws Throwable {
    final ProceedingJoinPoint joinPoint = mock();
    final MethodSignature signature = mock();
    when(joinPoint.getSignature()).thenReturn(signature);
    when(signature.getMethod())
        .thenReturn(TracedTarget.class.getDeclaredMethod("lookup", String.class));
    when(joinPoint.getArgs()).thenReturn(new Object[] {"student-42"});
    when(joinPoint.proceed()).thenReturn("Ada");

    final WithSpanAspect aspect =
        new WithSpanAspect(
            new StaticListableBeanFactory().getBeanProvider(OpenTelemetry.class));

    assertThat(new TracedTarget().lookup("student-42")).isEqualTo("student-42");
    assertThat(aspect.annotated(joinPoint)).isEqualTo("Ada");
  }

  private static final class TracedTarget {
    @WithSpan(value = "student.lookup", kind = SpanKind.SERVER)
    String lookup(@SpanAttribute("student.id") final String id) {
      return id;
    }
  }
}
