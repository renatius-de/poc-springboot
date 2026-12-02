package de.renatius.poc.springboot.grpc.service;

import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.execute;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.notFound;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.parseUuid;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.requireText;
import static de.renatius.poc.springboot.grpc.support.GrpcPagingSupport.toPageable;
import static de.renatius.poc.springboot.grpc.support.GrpcSpecificationSupport.likeIgnoreCase;

import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.mapper.StudentMapper;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.v1.CreateStudentRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteStudentRequest;
import de.renatius.poc.springboot.grpc.v1.GetStudentRequest;
import de.renatius.poc.springboot.grpc.v1.SearchStudentsRequest;
import de.renatius.poc.springboot.grpc.v1.SearchStudentsResponse;
import de.renatius.poc.springboot.grpc.v1.StudentServiceGrpc;
import de.renatius.poc.springboot.grpc.v1.UpdateStudentRequest;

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
public class StudentGrpcService extends StudentServiceGrpc.StudentServiceImplBase {
  private static final String RESOURCE_STUDENT = "Student";

  private final StudentRepository studentRepository;
  private final StudentMapper studentMapper;
  private final AcademicGrpcMapper grpcMapper;

  @WithSpan
  @Override
  public void createStudent(
      final CreateStudentRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Student> responseObserver) {
    log.debug("gRPC createStudent invoked");
    execute(
        responseObserver,
        () -> {
          final String firstName = requireText(request.getFirstName(), "first_name");
          final String lastName = requireText(request.getLastName(), "last_name");
          final var toCreate = studentMapper.toEntity(new StudentDto(null, firstName, lastName));
          if (toCreate == null) {
            throw new IllegalArgumentException("Student input could not be mapped");
          }
          final Student saved = studentRepository.save(toCreate);
          return grpcMapper.toProto(studentMapper.toDto(saved));
        });
  }

  @WithSpan
  @Override
  public void getStudent(
      final GetStudentRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Student> responseObserver) {
    log.debug("gRPC getStudent invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Student student =
              studentRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_STUDENT, id));
          return grpcMapper.toProto(studentMapper.toDto(student));
        });
  }

  @WithSpan
  @Override
  public void updateStudent(
      final UpdateStudentRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Student> responseObserver) {
    log.debug("gRPC updateStudent invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final String firstName = requireText(request.getFirstName(), "first_name");
          final String lastName = requireText(request.getLastName(), "last_name");
          final Student student =
              studentRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_STUDENT, id));
          student.setFirstName(firstName);
          student.setLastName(lastName);
          final Student updated = studentRepository.save(student);
          return grpcMapper.toProto(studentMapper.toDto(updated));
        });
  }

  @WithSpan
  @Override
  public void deleteStudent(
      final DeleteStudentRequest request, final StreamObserver<Empty> responseObserver) {
    log.debug("gRPC deleteStudent invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Student student =
              studentRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_STUDENT, id));
          studentRepository.delete(student);
          return Empty.getDefaultInstance();
        });
  }

  @WithSpan
  @Override
  public void searchStudents(
      final SearchStudentsRequest request,
      final StreamObserver<SearchStudentsResponse> responseObserver) {
    log.debug("gRPC searchStudents invoked");
    execute(
        responseObserver,
        () -> {
          final String firstName = request.hasFirstName() ? request.getFirstName() : null;
          final String lastName = request.hasLastName() ? request.getLastName() : null;
          Specification<Student> specification = (root, query, cb) -> cb.conjunction();
          if (firstName != null && !firstName.isBlank()) {
            specification = specification.and(likeIgnoreCase("firstName", firstName));
          }
          if (lastName != null && !lastName.isBlank()) {
            specification = specification.and(likeIgnoreCase("lastName", lastName));
          }
          final var pageable =
              toPageable(request.hasPage() ? request.getPage() : null, "lastName", "firstName");
          final var page =
              studentRepository.findAll(specification, pageable).map(studentMapper::toDto);
          return grpcMapper.toStudentSearchResponse(page);
        });
  }
}
