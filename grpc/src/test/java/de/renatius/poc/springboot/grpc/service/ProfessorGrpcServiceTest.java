package de.renatius.poc.springboot.grpc.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.mapper.ProfessorMapper;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.support.RecordingStreamObserver;
import de.renatius.poc.springboot.grpc.v1.CreateProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.GetProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsRequest;
import de.renatius.poc.springboot.grpc.v1.UpdateProfessorRequest;

import com.google.protobuf.Empty;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
class ProfessorGrpcServiceTest {

  @Mock private ProfessorRepository repository;

  private ProfessorGrpcService service;

  @BeforeEach
  public void setUp() {
    service =
        new ProfessorGrpcService(
            repository,
            Mappers.getMapper(ProfessorMapper.class),
            Mappers.getMapper(AcademicGrpcMapper.class));
  }

  @Test
  void createsGetsUpdatesAndDeletesProfessors() {
    final UUID id = UUID.randomUUID();
    final Professor professor =
        Professor.builder().id(id).title("Dr.").firstName("Ada").lastName("Lovelace").build();
    when(repository.save(any(Professor.class))).thenReturn(professor);
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> created =
        new RecordingStreamObserver<>();

    service.createProfessor(
        CreateProfessorRequest.newBuilder()
            .setTitle("Dr.")
            .setFirstName("Ada")
            .setLastName("Lovelace")
            .build(),
        created);

    assertThat(created.values())
        .singleElement()
        .satisfies(
            value -> {
              assertThat(value.getId()).isEqualTo(id.toString());
              assertThat(value.getTitle()).isEqualTo("Dr.");
            });

    when(repository.findById(id)).thenReturn(Optional.of(professor));
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> loaded =
        new RecordingStreamObserver<>();
    service.getProfessor(GetProfessorRequest.newBuilder().setId(id.toString()).build(), loaded);
    assertThat(loaded.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getLastName()).isEqualTo("Lovelace"));

    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> updated =
        new RecordingStreamObserver<>();
    service.updateProfessor(
        UpdateProfessorRequest.newBuilder()
            .setId(id.toString())
            .setTitle("Prof.")
            .setFirstName("Ada")
            .setLastName("Lovelace")
            .build(),
        updated);
    assertThat(updated.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getTitle()).isEqualTo("Prof."));

    final RecordingStreamObserver<Empty> deleted = new RecordingStreamObserver<>();
    service.deleteProfessor(
        DeleteProfessorRequest.newBuilder().setId(id.toString()).build(), deleted);
    assertThat(deleted.values()).hasSize(1);
    verify(repository).delete(professor);
  }

  @SuppressWarnings("unchecked")
  @Test
  void searchesProfessorsWithPageableResults() {
    final Professor professor =
        Professor.builder().title("Dr.").firstName("Ada").lastName("Lovelace").build();
    when(repository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(professor), PageRequest.of(0, 5), 1));
    final RecordingStreamObserver<
            de.renatius.poc.springboot.grpc.v1.SearchProfessorsResponse>
        response = new RecordingStreamObserver<>();

    service.searchProfessors(
        SearchProfessorsRequest.newBuilder()
            .setFirstName("Ada")
            .setPage(SearchPageRequest.newBuilder().setPage(0).setSize(5).build())
            .build(),
        response);

    assertThat(response.values())
        .singleElement()
        .satisfies(
            page -> {
              assertThat(page.getProfessorsCount()).isEqualTo(1);
              assertThat(page.getProfessors(0).getLastName()).isEqualTo("Lovelace");
            });
  }

  @Test
  void reportsUnknownProfessorAsNotFound() {
    final UUID missingId = UUID.randomUUID();
    when(repository.findById(missingId)).thenReturn(Optional.empty());
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> response =
        new RecordingStreamObserver<>();

    service.getProfessor(GetProfessorRequest.newBuilder().setId(missingId.toString()).build(), response);

    assertThat(response.error()).isInstanceOf(StatusRuntimeException.class);
    assertThat(((StatusRuntimeException) response.error()).getStatus().getCode())
        .isEqualTo(Status.Code.NOT_FOUND);
  }

  @Test
  void reportsMappingFailureThroughTheObserver() {
    final ProfessorMapper mapper = mock();
    when(mapper.toEntity(any(ProfessorDto.class))).thenReturn(null);
    final ProfessorGrpcService mappingFailureService =
        new ProfessorGrpcService(
            repository, mapper, Mappers.getMapper(AcademicGrpcMapper.class));
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> response =
        new RecordingStreamObserver<>();

    mappingFailureService.createProfessor(
        CreateProfessorRequest.newBuilder()
            .setTitle("Dr.")
            .setFirstName("Ada")
            .setLastName("Lovelace")
            .build(),
        response);

    assertThat(response.error()).isInstanceOf(StatusRuntimeException.class);
    assertThat(((StatusRuntimeException) response.error()).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
  }
}
