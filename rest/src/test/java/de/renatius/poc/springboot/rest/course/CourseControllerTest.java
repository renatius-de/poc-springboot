package de.renatius.poc.springboot.rest.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.rest.exception.ResourceNotFoundException;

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
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
class CourseControllerTest {

  @Mock private CourseRepository repository;
  @Mock private ProfessorRepository professorRepository;
  @Mock private CourseRestMapper mapper;

  private CourseController controller;

  @BeforeEach
  void setUp() {
    controller = new CourseController(repository, professorRepository, mapper);
  }

  @Test
  void createsCourseAndReturnsItsLocation() {
    final UUID courseId = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final CourseDto request = new CourseDto(null, "Algorithms", "A-1", professorId);
    final Course saved = Course.builder().id(courseId).name("Algorithms").room("A-1").build();
    when(professorRepository.existsById(professorId)).thenReturn(true);
    when(mapper.toEntityForCreate(request)).thenReturn(saved);
    when(repository.save(saved)).thenReturn(saved);
    when(mapper.toDto(saved)).thenReturn(new CourseDto(courseId, "Algorithms", "A-1", professorId));

    final var response = controller.create(request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getLocation()).hasToString("/api/courses/" + courseId);
    assertThat(response.getBody())
        .isEqualTo(new CourseDto(courseId, "Algorithms", "A-1", professorId));
  }

  @SuppressWarnings("unchecked")
  @Test
  void readsAndSearchesCourses() {
    final UUID id = UUID.randomUUID();
    final Course course = Course.builder().id(id).name("Algorithms").build();
    final CourseDto dto = new CourseDto(id, "Algorithms", null, null);
    when(repository.findById(id)).thenReturn(Optional.of(course));
    when(mapper.toDto(course)).thenReturn(dto);

    assertThat(controller.getById(id)).isEqualTo(dto);

    when(repository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(course), PageRequest.of(0, 5), 1));

    assertThat(controller.search("algo", PageRequest.of(0, 5)).getContent()).containsExactly(dto);
    assertThat(controller.search(null, PageRequest.of(0, 5)).getTotalElements()).isEqualTo(1);
  }

  @Test
  void updatesAndDeletesCourse() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course course = Course.builder().id(id).name("Algorithms").build();
    final Professor professor =
        Professor.builder().id(professorId).firstName("Ada").lastName("Lovelace").build();
    final CourseDto update = new CourseDto(id, "Advanced Algorithms", "B-2", professorId);
    when(professorRepository.existsById(professorId)).thenReturn(true);
    when(professorRepository.getReferenceById(professorId)).thenReturn(professor);
    when(repository.findById(id)).thenReturn(Optional.of(course));
    when(repository.save(course)).thenReturn(course);
    when(mapper.toDto(course)).thenReturn(update);

    assertThat(controller.update(id, update)).isEqualTo(update);
    assertThat(course.getName()).isEqualTo("Advanced Algorithms");
    assertThat(course.getProfessor()).isSameAs(professor);

    assertThat(controller.delete(id).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    verify(repository).delete(course);
  }

  @Test
  void rejectsInvalidRequestsAndUnknownCourses() {
    final UUID professorId = UUID.randomUUID();
    when(professorRepository.existsById(professorId)).thenReturn(false);

    final var courseDto = new CourseDto(null, "Algorithms", "A-1", professorId);
    assertThatThrownBy(() -> controller.create(courseDto))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("does not exist");
    assertThatThrownBy(() -> controller.create(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Request body must not be null");

    final UUID courseId = UUID.randomUUID();
    assertThatThrownBy(() -> controller.getById(courseId))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Course");
  }
}
