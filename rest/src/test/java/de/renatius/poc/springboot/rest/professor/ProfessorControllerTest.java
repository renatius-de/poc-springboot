package de.renatius.poc.springboot.rest.professor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;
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
class ProfessorControllerTest {

  @Mock private ProfessorRepository repository;
  @Mock private ProfessorRestMapper mapper;

  private ProfessorController controller;

  @BeforeEach
  void setUp() {
    controller = new ProfessorController(repository, mapper);
  }

  @Test
  void createsProfessorAndReturnsItsLocation() {
    final UUID id = UUID.randomUUID();
    final ProfessorDto request = new ProfessorDto(null, "Dr.", "Ada", "Lovelace");
    final Professor saved =
        Professor.builder()
            .id(id)
            .title("Dr.")
            .firstName("Ada")
            .lastName("Lovelace")
            .build();
    when(mapper.toEntityForCreate(request)).thenReturn(saved);
    when(repository.save(saved)).thenReturn(saved);
    when(mapper.toDto(saved)).thenReturn(new ProfessorDto(id, "Dr.", "Ada", "Lovelace"));

    final var response = controller.create(request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getLocation()).hasToString("/api/professors/" + id);
    assertThat(response.getBody()).isEqualTo(new ProfessorDto(id, "Dr.", "Ada", "Lovelace"));
  }

  @SuppressWarnings("unchecked")
  @Test
  void readsAndSearchesProfessors() {
    final UUID id = UUID.randomUUID();
    final Professor professor =
        Professor.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    final ProfessorDto dto = new ProfessorDto(id, null, "Ada", "Lovelace");
    when(repository.findById(id)).thenReturn(Optional.of(professor));
    when(mapper.toDto(professor)).thenReturn(dto);

    assertThat(controller.getById(id)).isEqualTo(dto);

    when(repository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(professor), PageRequest.of(0, 5), 1));

    assertThat(controller.search("Ada", "Lovelace", PageRequest.of(0, 5)).getContent())
        .containsExactly(dto);
    assertThat(controller.search(null, null, PageRequest.of(0, 5)).getTotalElements())
        .isEqualTo(1);
  }

  @Test
  void updatesAndDeletesProfessor() {
    final UUID id = UUID.randomUUID();
    final Professor professor =
        Professor.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    final ProfessorDto updated = new ProfessorDto(id, "Prof.", "Ada", "Lovelace");
    when(repository.findById(id)).thenReturn(Optional.of(professor));
    when(repository.save(professor)).thenReturn(professor);
    when(mapper.toDto(professor)).thenReturn(updated);

    assertThat(controller.update(id, updated)).isEqualTo(updated);
    assertThat(professor.getTitle()).isEqualTo("Prof.");

    assertThat(controller.delete(id).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    verify(repository).delete(professor);
  }

  @Test
  void rejectsInvalidRequestsAndUnknownProfessors() {
    assertThatThrownBy(() -> controller.create(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Request body must not be null");
    
    final var request = new ProfessorDto(null, null, "", "Lovelace");
    assertThatThrownBy(() -> controller.create(request))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("firstName must not be blank");

    final UUID id = UUID.randomUUID();
    assertThatThrownBy(() -> controller.getById(id))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Professor");
  }
}
