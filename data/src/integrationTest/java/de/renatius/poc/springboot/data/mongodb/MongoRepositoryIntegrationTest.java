package de.renatius.poc.springboot.data.mongodb;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.IntegrationTestApplication;
import de.renatius.poc.springboot.data.mongodb.document.CourseDocument;
import de.renatius.poc.springboot.data.mongodb.document.ProfessorDocument;
import de.renatius.poc.springboot.data.mongodb.document.StudentDocument;
import de.renatius.poc.springboot.data.mongodb.repository.CourseMongoRepository;
import de.renatius.poc.springboot.data.mongodb.repository.ProfessorMongoRepository;
import de.renatius.poc.springboot.data.mongodb.repository.StudentMongoRepository;
import de.renatius.poc.springboot.testsupport.AbstractPostgresMongoTestcontainersTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;
import java.util.UUID;

@SpringBootTest(classes = IntegrationTestApplication.class)
@ActiveProfiles("mongodb")
class MongoRepositoryIntegrationTest extends AbstractPostgresMongoTestcontainersTest {

  private final ProfessorMongoRepository professorRepository;
  private final CourseMongoRepository courseRepository;
  private final StudentMongoRepository studentRepository;

  MongoRepositoryIntegrationTest(
      final ProfessorMongoRepository professorRepository,
      final CourseMongoRepository courseRepository,
      final StudentMongoRepository studentRepository) {
    this.professorRepository = professorRepository;
    this.courseRepository = courseRepository;
    this.studentRepository = studentRepository;
  }

  @BeforeEach
  public void clearRepositories() {
    studentRepository.deleteAll();
    courseRepository.deleteAll();
    professorRepository.deleteAll();
  }

  @Test
  void shouldPersistAndReadDocumentsWithUuidIdsAndRelationships() {
    UUID professorId = UUID.randomUUID();
    UUID courseId = UUID.randomUUID();
    UUID studentId = UUID.randomUUID();

    professorRepository.save(new ProfessorDocument(professorId, "Dr.", "Ada", "Lovelace"));
    courseRepository.save(new CourseDocument(courseId, "Algorithms", "A-101", professorId));
    studentRepository.save(new StudentDocument(studentId, "Alan", "Turing", Set.of(courseId)));

    assertThat(professorRepository.findById(professorId))
        .hasValueSatisfying(professor -> assertThat(professor.getLastName()).isEqualTo("Lovelace"));
    assertThat(courseRepository.findById(courseId))
        .hasValueSatisfying(course -> assertThat(course.getProfessorId()).isEqualTo(professorId));
    assertThat(studentRepository.findById(studentId))
        .hasValueSatisfying(
            student -> assertThat(student.getCourseIds()).isEqualTo(Set.of(courseId)));
  }
}
