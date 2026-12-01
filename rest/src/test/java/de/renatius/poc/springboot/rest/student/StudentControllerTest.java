package de.renatius.poc.springboot.rest.student;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.repository.StudentRepository;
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
class StudentControllerTest {

  @Mock private StudentRepository repository;
  @Mock private StudentRestMapper mapper;

  private StudentController controller;

  @BeforeEach
  void setUp() {
    controller = new StudentController(repository, mapper);
  }

  @Test
  void createsStudentAndReturnsItsLocation() {
    final UUID id = UUID.randomUUID();
    final StudentDto request = new StudentDto(null, "Ada", "Lovelace");
    final Student saved = Student.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    when(mapper.toEntityForCreate(request)).thenReturn(saved);
    when(repository.save(saved)).thenReturn(saved);
    when(mapper.toDto(saved)).thenReturn(new StudentDto(id, "Ada", "Lovelace"));

    final var response = controller.create(request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getLocation()).hasToString("/api/students/" + id);
    assertThat(response.getBody()).isEqualTo(new StudentDto(id, "Ada", "Lovelace"));
  }

  @SuppressWarnings("unchecked")
  @Test
  void readsAndSearchesStudents() {
    final UUID id = UUID.randomUUID();
    final Student student = Student.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    final StudentDto dto = new StudentDto(id, "Ada", "Lovelace");
    when(repository.findById(id)).thenReturn(Optional.of(student));
    when(mapper.toDto(student)).thenReturn(dto);

    assertThat(controller.getById(id)).isEqualTo(dto);

    when(repository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(student), PageRequest.of(0, 5), 1));

    assertThat(controller.search("Ada", "Lovelace", PageRequest.of(0, 5)).getContent())
        .containsExactly(dto);
    assertThat(controller.search(null, null, PageRequest.of(0, 5)).getTotalElements())
        .isEqualTo(1);
  }

  @Test
  void updatesAndDeletesStudent() {
    final UUID id = UUID.randomUUID();
    final Student student = Student.builder().id(id).firstName("Alan").lastName("Turing").build();
    final StudentDto updated = new StudentDto(id, "Alan Mathison", "Turing");
    when(repository.findById(id)).thenReturn(Optional.of(student));
    when(repository.save(student)).thenReturn(student);
    when(mapper.toDto(student)).thenReturn(updated);

    assertThat(controller.update(id, updated)).isEqualTo(updated);
    assertThat(student.getFirstName()).isEqualTo("Alan Mathison");

    assertThat(controller.delete(id).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    verify(repository).delete(student);
  }

  @Test
  void rejectsInvalidRequestsAndUnknownStudents() {
    assertThatThrownBy(() -> controller.create(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Request body must not be null");

    final var request = new StudentDto(null, "", "Lovelace");
    assertThatThrownBy(() -> controller.create(request))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("firstName must not be blank");

    final UUID id = UUID.randomUUID();
    assertThatThrownBy(() -> controller.getById(id))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Student");
  }
}
