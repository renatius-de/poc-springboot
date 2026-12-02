package de.renatius.poc.springboot.grpc.service;

import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.execute;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.notFound;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.parseUuid;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.requireText;
import static de.renatius.poc.springboot.grpc.support.GrpcPagingSupport.toPageable;
import static de.renatius.poc.springboot.grpc.support.GrpcSpecificationSupport.likeIgnoreCase;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.mapper.ProfessorMapper;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.v1.CreateProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.GetProfessorRequest;
import de.renatius.poc.springboot.grpc.v1.ProfessorServiceGrpc;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsRequest;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsResponse;
import de.renatius.poc.springboot.grpc.v1.UpdateProfessorRequest;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.grpc.server.service.GrpcService;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@GrpcService
@Profile("postgresql | (!mongodb & !postgresql)")
public class ProfessorGrpcService extends ProfessorServiceGrpc.ProfessorServiceImplBase {
  private static final String RESOURCE_PROFESSOR = "Professor";

  private final ProfessorRepository professorRepository;
  private final ProfessorMapper professorMapper;
  private final AcademicGrpcMapper grpcMapper;

  @WithSpan
  @Override
  public void createProfessor(
      final CreateProfessorRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> responseObserver) {
    log.debug("gRPC createProfessor invoked");
    execute(
        responseObserver,
        () -> {
          final String title = requireText(request.getTitle(), "title");
          final String firstName = requireText(request.getFirstName(), "first_name");
          final String lastName = requireText(request.getLastName(), "last_name");
          final var toCreate =
              professorMapper.toEntity(new ProfessorDto(null, title, firstName, lastName));
          if (toCreate == null) {
            throw new IllegalArgumentException("Professor input could not be mapped");
          }
          final Professor saved = professorRepository.save(toCreate);
          return grpcMapper.toProto(professorMapper.toDto(saved));
        });
  }

  @WithSpan
  @Override
  public void getProfessor(
      final GetProfessorRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> responseObserver) {
    log.debug("gRPC getProfessor invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Professor professor =
              professorRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, id));
          return grpcMapper.toProto(professorMapper.toDto(professor));
        });
  }

  @WithSpan
  @Override
  public void updateProfessor(
      final UpdateProfessorRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Professor> responseObserver) {
    log.debug("gRPC updateProfessor invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final String title = requireText(request.getTitle(), "title");
          final String firstName = requireText(request.getFirstName(), "first_name");
          final String lastName = requireText(request.getLastName(), "last_name");
          final Professor professor =
              professorRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, id));
          professor.setTitle(title);
          professor.setFirstName(firstName);
          professor.setLastName(lastName);
          final Professor updated = professorRepository.save(professor);
          return grpcMapper.toProto(professorMapper.toDto(updated));
        });
  }

  @WithSpan
  @Override
  public void deleteProfessor(
      final DeleteProfessorRequest request, final StreamObserver<Empty> responseObserver) {
    log.debug("gRPC deleteProfessor invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Professor professor =
              professorRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, id));
          professorRepository.delete(professor);
          return Empty.getDefaultInstance();
        });
  }

  @WithSpan
  @Override
  public void searchProfessors(
      final SearchProfessorsRequest request,
      final StreamObserver<SearchProfessorsResponse> responseObserver) {
    log.debug("gRPC searchProfessors invoked");
    execute(
        responseObserver,
        () -> {
          final String firstName = request.hasFirstName() ? request.getFirstName() : null;
          final String lastName = request.hasLastName() ? request.getLastName() : null;
          Specification<Professor> specification = (root, query, cb) -> cb.conjunction();
          if (firstName != null && !firstName.isBlank()) {
            specification = specification.and(likeIgnoreCase("firstName", firstName));
          }
          if (lastName != null && !lastName.isBlank()) {
            specification = specification.and(likeIgnoreCase("lastName", lastName));
          }
          final var pageable =
              toPageable(request.hasPage() ? request.getPage() : null, "lastName", "firstName");
          final var page =
              professorRepository.findAll(specification, pageable).map(professorMapper::toDto);
          return grpcMapper.toProfessorSearchResponse(page);
        });
  }
}
