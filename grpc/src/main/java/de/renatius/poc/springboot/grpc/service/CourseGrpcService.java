package de.renatius.poc.springboot.grpc.service;

import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.execute;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.notFound;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.parseUuid;
import static de.renatius.poc.springboot.grpc.support.GrpcErrorSupport.requireText;
import static de.renatius.poc.springboot.grpc.support.GrpcPagingSupport.toPageable;
import static de.renatius.poc.springboot.grpc.support.GrpcSpecificationSupport.likeIgnoreCase;

import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.mapper.CourseMapper;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.v1.CourseServiceGrpc;
import de.renatius.poc.springboot.grpc.v1.CreateCourseRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteCourseRequest;
import de.renatius.poc.springboot.grpc.v1.GetCourseRequest;
import de.renatius.poc.springboot.grpc.v1.SearchCoursesRequest;
import de.renatius.poc.springboot.grpc.v1.SearchCoursesResponse;
import de.renatius.poc.springboot.grpc.v1.UpdateCourseRequest;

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
public class CourseGrpcService extends CourseServiceGrpc.CourseServiceImplBase {
  private static final String RESOURCE_COURSE = "Course";
  private static final String RESOURCE_PROFESSOR = "Professor";
  private static final String FIELD_NAME = "name";

  private final CourseRepository courseRepository;
  private final ProfessorRepository professorRepository;
  private final CourseMapper courseMapper;
  private final AcademicGrpcMapper grpcMapper;

  @WithSpan
  @Override
  public void createCourse(
      final CreateCourseRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Course> responseObserver) {
    log.debug("gRPC createCourse invoked");
    execute(
        responseObserver,
        () -> {
          final String name = requireText(request.getName(), FIELD_NAME);
          final String room = requireText(request.getRoom(), "room");
          final UUID professorId = parseUuid(request.getProfessorId(), "professor_id");
          final Professor professor =
              professorRepository
                  .findById(professorId)
                  .orElseThrow(() -> notFound(RESOURCE_PROFESSOR, professorId));

          final Course course = new Course();
          course.setName(name);
          course.setRoom(room);
          course.setProfessor(professor);

          final Course saved = courseRepository.save(course);
          return grpcMapper.toProto(courseMapper.toDto(saved));
        });
  }

  @WithSpan
  @Override
  public void getCourse(
      final GetCourseRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Course> responseObserver) {
    log.debug("gRPC getCourse invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Course course =
              courseRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_COURSE, id));
          return grpcMapper.toProto(courseMapper.toDto(course));
        });
  }

  @WithSpan
  @Override
  public void updateCourse(
      final UpdateCourseRequest request,
      final StreamObserver<de.renatius.poc.springboot.grpc.v1.Course> responseObserver) {
    log.debug("gRPC updateCourse invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final String name = requireText(request.getName(), FIELD_NAME);
          final String room = requireText(request.getRoom(), "room");
          final UUID professorId = parseUuid(request.getProfessorId(), "professor_id");

          final Course course =
              courseRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_COURSE, id));
          final Professor professor =
              professorRepository
                  .findById(professorId)
                  .orElseThrow(() -> notFound(RESOURCE_PROFESSOR, professorId));

          course.setName(name);
          course.setRoom(room);
          course.setProfessor(professor);

          final Course updated = courseRepository.save(course);
          return grpcMapper.toProto(courseMapper.toDto(updated));
        });
  }

  @WithSpan
  @Override
  public void deleteCourse(
      final DeleteCourseRequest request, final StreamObserver<Empty> responseObserver) {
    log.debug("gRPC deleteCourse invoked");
    execute(
        responseObserver,
        () -> {
          final UUID id = parseUuid(request.getId(), "id");
          final Course course =
              courseRepository.findById(id).orElseThrow(() -> notFound(RESOURCE_COURSE, id));
          courseRepository.delete(course);
          return Empty.getDefaultInstance();
        });
  }

  @WithSpan
  @Override
  public void searchCourses(
      final SearchCoursesRequest request,
      final StreamObserver<SearchCoursesResponse> responseObserver) {
    log.debug("gRPC searchCourses invoked");
    execute(
        responseObserver,
        () -> {
          final String name = request.hasName() ? request.getName() : null;
          final Specification<Course> specification =
              Specification.where(likeIgnoreCase(FIELD_NAME, name));
          final var pageable = toPageable(request.hasPage() ? request.getPage() : null, FIELD_NAME);
          final var page =
              courseRepository.findAll(specification, pageable).map(courseMapper::toDto);
          return grpcMapper.toCourseSearchResponse(page);
        });
  }
}
