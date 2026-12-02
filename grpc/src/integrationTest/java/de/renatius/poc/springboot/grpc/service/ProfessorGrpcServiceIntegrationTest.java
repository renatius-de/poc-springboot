package de.renatius.poc.springboot.grpc.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.grpc.testsupport.AbstractTestcontainersTest;
import de.renatius.poc.springboot.grpc.v1.CreateProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.GetProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.ProfessorServiceGrpc;
import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsRequest;
import de.renatius.poc.springboot.grpc.v1.UpdateProfessorRequest;

import io.grpc.BindableService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

class ProfessorGrpcServiceIntegrationTest extends AbstractTestcontainersTest {

  private final ProfessorRepository professorRepository;

  private ProfessorServiceGrpc.ProfessorServiceBlockingStub client;

  ProfessorGrpcServiceIntegrationTest(
      final List<BindableService> bindableServices, final ProfessorRepository professorRepository) {
    super(bindableServices);
    this.professorRepository = professorRepository;
  }

  @BeforeEach
  public void setUpClient() {
    client = ProfessorServiceGrpc.newBlockingStub(channel);
  }

  @Test
  void shouldCreateAndGetProfessor() {
    final var created =
        client.createProfessor(
            CreateProfessorRequest.newBuilder()
                .setTitle("Dr.")
                .setFirstName("Ada")
                .setLastName("Lovelace")
                .build());

    assertThat(created.getId()).isNotBlank();
    assertThat(created.getTitle()).isEqualTo("Dr.");

    final var loaded =
        client.getProfessor(GetProfessorRequest.newBuilder().setId(created.getId()).build());
    assertThat(loaded.getId()).isEqualTo(created.getId());
    assertThat(loaded.getLastName()).isEqualTo("Lovelace");
  }

  @Test
  void shouldUpdateProfessor() {
    final Professor existing =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Barbara").lastName("Liskov").build());
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved professor to have an ID.");

    final var updated =
        client.updateProfessor(
            UpdateProfessorRequest.newBuilder()
                .setId(existingId.toString())
                .setTitle("Prof.")
                .setFirstName("Barbara")
                .setLastName("Liskov")
                .build());

    assertThat(updated.getTitle()).isEqualTo("Prof.");
  }

  @Test
  void shouldDeleteProfessor() {
    final Professor existing =
        professorRepository.save(
            Professor.builder().title("Dr.").firstName("Grace").lastName("Hopper").build());
    final UUID existingId =
        Objects.requireNonNull(existing.getId(), "Expected saved professor to have an ID.");

    client.deleteProfessor(
        DeleteProfessorRequest.newBuilder().setId(existingId.toString()).build());

    assertThat(professorRepository.findById(existingId)).isEmpty();
  }

  @Test
  void shouldSearchProfessorsWithPaging() {
    professorRepository.save(
        Professor.builder().title("Dr.").firstName("Ada").lastName("Lovelace").build());
    professorRepository.save(
        Professor.builder().title("Prof.").firstName("Alan").lastName("Kay").build());

    final var response =
        client.searchProfessors(
            SearchProfessorsRequest.newBuilder()
                .setFirstName("al")
                .setPage(SearchPageRequest.newBuilder().setPage(0).setSize(10).build())
                .build());

    assertThat(response.getProfessorsCount()).isEqualTo(1);
    assertThat(response.getProfessors(0).getFirstName()).isEqualTo("Alan");
    assertThat(response.getSize()).isEqualTo(10);
  }

  @Test
  void shouldReturnInvalidArgumentForBlankTitle() {
    assertThatThrownBy(
            () ->
                client.createProfessor(
                    CreateProfessorRequest.newBuilder()
                        .setTitle("")
                        .setFirstName("Ada")
                        .setLastName("Lovelace")
                        .build()))
        .isInstanceOf(StatusRuntimeException.class)
        .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
  }

  @Test
  void shouldReturnNotFoundForDeleteUnknownProfessor() {
    assertThatThrownBy(
            () ->
                client.deleteProfessor(
                    DeleteProfessorRequest.newBuilder()
                        .setId(UUID.randomUUID().toString())
                        .build()))
        .isInstanceOf(StatusRuntimeException.class)
        .extracting(ex -> ((StatusRuntimeException) ex).getStatus().getCode())
        .isEqualTo(Status.Code.NOT_FOUND);
  }
}
