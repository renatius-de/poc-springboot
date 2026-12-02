package de.renatius.poc.springboot.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.mapper.CourseMapper;
import de.renatius.poc.springboot.data.mapper.ProfessorMapper;
import de.renatius.poc.springboot.data.mapper.StudentMapper;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.data.repository.StudentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
class AcademicControllerTest {

  private static final String ADA = "Ada";
  private static final String LOVELACE = "Lovelace";
  private static final String DR = "Dr.";
  private static final String ALGORITHMS = "Algorithms";
  private static final String ROOM_A1 = "A-1";

  @Mock private StudentRepository studentRepository;
  @Mock private ProfessorRepository professorRepository;
  @Mock private CourseRepository courseRepository;
  @Mock private StudentMapper studentMapper;
  @Mock private ProfessorMapper professorMapper;
  @Mock private CourseMapper courseMapper;

  private AcademicController controller;

  @BeforeEach
  void setUp() {
    controller =
        new AcademicController(
            studentRepository,
            professorRepository,
            courseRepository,
            studentMapper,
            professorMapper,
            courseMapper);
  }

  @Test
  void shouldRejectBlankStudentNameBeforeSaving() {
    AcademicController.StudentInput input = new AcademicController.StudentInput("", LOVELACE);

    assertThatThrownBy(() -> controller.createStudent(input))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("firstName and lastName must not be blank");

    verifyNoInteractions(studentRepository, studentMapper);
  }

  @Test
  void shouldRejectMalformedStudentIdBeforeLookingUpStudent() {
    assertThatThrownBy(() -> controller.student("not-a-uuid"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("id must be a valid UUID");

    verifyNoInteractions(studentRepository, studentMapper);
  }

  @Test
  void shouldRejectUnknownStudentId() {
    final UUID missingId = UUID.randomUUID();
    when(studentRepository.findById(missingId)).thenReturn(Optional.empty());

    final var string = missingId.toString();
    assertThatThrownBy(() -> controller.student(string))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Student")
        .hasMessageContaining(missingId.toString());
  }

  @Test
  void readsAndSearchesStudents() {
    final UUID studentId = UUID.randomUUID();
    final Student student =
        Student.builder().id(studentId).firstName(ADA).lastName(LOVELACE).build();
    final StudentDto dto = new StudentDto(studentId, ADA, LOVELACE);
    when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
    when(studentMapper.toDto(student)).thenReturn(dto);

    assertThat(controller.student(studentId.toString())).isEqualTo(dto);

    when(studentRepository.findAll(
            org.mockito.ArgumentMatchers.<Specification<Student>>any(), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(student), PageRequest.of(0, 5), 1));

    final AcademicController.StudentPage page =
        controller.students(ADA, LOVELACE, 0, 5);

    assertThat(page.content()).containsExactly(dto);
    assertThat(page.totalElements()).isEqualTo(1);
    assertThat(page.page()).isZero();
  }

  @Test
  void createsUpdatesAndDeletesStudents() {
    final UUID studentId = UUID.randomUUID();
    final Student student =
        Student.builder().id(studentId).firstName(ADA).lastName(LOVELACE).build();
    final StudentDto dto = new StudentDto(studentId, ADA, LOVELACE);
    when(studentMapper.toEntity(new StudentDto(null, ADA, LOVELACE))).thenReturn(student);
    when(studentRepository.save(student)).thenReturn(student);
    when(studentMapper.toDto(student)).thenReturn(dto);

    assertThat(controller.createStudent(new AcademicController.StudentInput(ADA, LOVELACE)))
        .isEqualTo(dto);

    when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
    when(studentRepository.save(student)).thenReturn(student);

    assertThat(
            controller.updateStudent(
                studentId.toString(), new AcademicController.StudentInput("Augusta", LOVELACE)))
        .isEqualTo(dto);
    assertThat(student.getFirstName()).isEqualTo("Augusta");

    assertThat(controller.deleteStudent(studentId.toString())).isTrue();
    verify(studentRepository).delete(student);
  }

  @Test
  void createsUpdatesAndDeletesProfessors() {
    final UUID professorId = UUID.randomUUID();
    final Professor professor =
        Professor.builder()
            .id(professorId)
            .title(DR)
            .firstName(ADA)
            .lastName(LOVELACE)
            .build();
    final ProfessorDto dto = new ProfessorDto(professorId, DR, ADA, LOVELACE);
    when(professorMapper.toEntity(new ProfessorDto(null, DR, ADA, LOVELACE)))
        .thenReturn(professor);
    when(professorRepository.save(professor)).thenReturn(professor);
    when(professorMapper.toDto(professor)).thenReturn(dto);

    assertThat(
            controller.createProfessor(
                new AcademicController.ProfessorInput(DR, ADA, LOVELACE)))
        .isEqualTo(dto);

    when(professorRepository.findById(professorId)).thenReturn(Optional.of(professor));

    assertThat(
            controller.updateProfessor(
                professorId.toString(),
                new AcademicController.ProfessorInput("Prof.", ADA, LOVELACE)))
        .isEqualTo(dto);
    assertThat(professor.getTitle()).isEqualTo("Prof.");

    assertThat(controller.deleteProfessor(professorId.toString())).isTrue();
    verify(professorRepository).delete(professor);
  }

  @Test
  void searchesProfessorsAndReadsOneById() {
    final UUID professorId = UUID.randomUUID();
    final Professor professor =
        Professor.builder().id(professorId).firstName(ADA).lastName(LOVELACE).build();
    final ProfessorDto dto = new ProfessorDto(professorId, null, ADA, LOVELACE);
    when(professorRepository.findById(professorId)).thenReturn(Optional.of(professor));
    when(professorMapper.toDto(professor)).thenReturn(dto);

    assertThat(controller.professor(professorId.toString())).isEqualTo(dto);

    when(professorRepository.findAll(
            org.mockito.ArgumentMatchers.<Specification<Professor>>any(), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(professor), PageRequest.of(0, 5), 1));

    final AcademicController.ProfessorPage page =
        controller.professors(ADA, null, 0, 5);

    assertThat(page.content()).containsExactly(dto);
    assertThat(page.totalElements()).isEqualTo(1);
  }

  @Test
  void createsUpdatesAndDeletesCourses() {
    final UUID courseId = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course course =
        Course.builder().id(courseId).name(ALGORITHMS).room(ROOM_A1).build();
    final Professor professor =
        Professor.builder().id(professorId).firstName(ADA).lastName(LOVELACE).build();
    final CourseDto dto = new CourseDto(courseId, ALGORITHMS, ROOM_A1, professorId);
    when(professorRepository.existsById(professorId)).thenReturn(true);
    when(professorRepository.getReferenceById(professorId)).thenReturn(professor);
    when(courseRepository.save(any(Course.class))).thenReturn(course);
    when(courseMapper.toDto(course)).thenReturn(dto);

    assertThat(
            controller.createCourse(
                new AcademicController.CourseInput(ALGORITHMS, ROOM_A1, professorId)))
        .isEqualTo(dto);

    when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

    assertThat(
            controller.updateCourse(
                courseId.toString(),
                new AcademicController.CourseInput("Advanced Algorithms", "B-2", professorId)))
        .isEqualTo(dto);
    assertThat(course.getName()).isEqualTo("Advanced Algorithms");
    assertThat(course.getRoom()).isEqualTo("B-2");

    assertThat(controller.deleteCourse(courseId.toString())).isTrue();
    verify(courseRepository).delete(course);
  }

  @Test
  void readsAndSearchesCourses() {
    final UUID courseId = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course course =
        Course.builder().id(courseId).name(ALGORITHMS).build();
    final CourseDto dto = new CourseDto(courseId, ALGORITHMS, null, professorId);
    when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
    when(courseMapper.toDto(course)).thenReturn(dto);

    assertThat(controller.course(courseId.toString())).isEqualTo(dto);

    when(courseRepository.findAll(
            org.mockito.ArgumentMatchers.<Specification<Course>>any(), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(course), PageRequest.of(0, 5), 1));

    final AcademicController.CoursePage page = controller.courses("alg", 0, 5);

    assertThat(page.content()).containsExactly(dto);
    assertThat(page.totalElements()).isEqualTo(1);
  }

  @Test
  void rejectsInvalidCourseInputsBeforeSaving() {
    final UUID professorId = UUID.randomUUID();
    when(professorRepository.existsById(professorId)).thenReturn(false);

    final var courseInput = new AcademicController.CourseInput(ALGORITHMS, ROOM_A1, professorId);
    assertThatThrownBy(() -> controller.createCourse(courseInput))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("does not exist");

    final var professorInput = new AcademicController.ProfessorInput(null, "", "");
    assertThatThrownBy(() -> controller.createProfessor(professorInput))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("firstName and lastName must not be blank");
  }
}
