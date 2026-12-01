package de.renatius.poc.springboot.grpc.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.mapper.CourseMapper;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.support.RecordingStreamObserver;
import de.renatius.poc.springboot.grpc.v1.CreateCourseRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteCourseRequest;
import de.renatius.poc.springboot.grpc.v1.GetCourseRequest;
import de.renatius.poc.springboot.grpc.v1.SearchCoursesRequest;
import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.UpdateCourseRequest;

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
class CourseGrpcServiceTest {

  @Mock private CourseRepository courseRepository;
  @Mock private ProfessorRepository professorRepository;

  private CourseGrpcService service;

  @BeforeEach
  public void setUp() {
    service =
        new CourseGrpcService(
            courseRepository,
            professorRepository,
            Mappers.getMapper(CourseMapper.class),
            Mappers.getMapper(AcademicGrpcMapper.class));
  }

  @Test
  void createsGetsUpdatesAndDeletesCourses() {
    final UUID courseId = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Professor professor =
        Professor.builder().id(professorId).firstName("Ada").lastName("Lovelace").build();
    final Course course =
        Course.builder()
            .id(courseId)
            .name("Algorithms")
            .room("A-1")
            .professor(professor)
            .build();
    when(professorRepository.findById(professorId)).thenReturn(Optional.of(professor));
    when(courseRepository.save(any(Course.class))).thenReturn(course);
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Course> created =
        new RecordingStreamObserver<>();

    service.createCourse(
        CreateCourseRequest.newBuilder()
            .setName("Algorithms")
            .setRoom("A-1")
            .setProfessorId(professorId.toString())
            .build(),
        created);

    assertThat(created.values())
        .singleElement()
        .satisfies(
            value -> {
              assertThat(value.getId()).isEqualTo(courseId.toString());
              assertThat(value.getProfessorId()).isEqualTo(professorId.toString());
            });

    when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Course> loaded =
        new RecordingStreamObserver<>();
    service.getCourse(GetCourseRequest.newBuilder().setId(courseId.toString()).build(), loaded);
    assertThat(loaded.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getName()).isEqualTo("Algorithms"));

    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Course> updated =
        new RecordingStreamObserver<>();
    service.updateCourse(
        UpdateCourseRequest.newBuilder()
            .setId(courseId.toString())
            .setName("Advanced Algorithms")
            .setRoom("B-2")
            .setProfessorId(professorId.toString())
            .build(),
        updated);
    assertThat(updated.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getRoom()).isEqualTo("B-2"));

    final RecordingStreamObserver<Empty> deleted = new RecordingStreamObserver<>();
    service.deleteCourse(DeleteCourseRequest.newBuilder().setId(courseId.toString()).build(), deleted);
    assertThat(deleted.values()).hasSize(1);
    verify(courseRepository).delete(course);
  }

  @SuppressWarnings("unchecked")
  @Test
  void searchesCoursesWithPageableResults() {
    final Course course = Course.builder().name("Algorithms").room("A-1").build();
    when(courseRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(course), PageRequest.of(0, 5), 1));
    final RecordingStreamObserver<
            de.renatius.poc.springboot.grpc.v1.SearchCoursesResponse>
        response = new RecordingStreamObserver<>();

    service.searchCourses(
        SearchCoursesRequest.newBuilder()
            .setName("algo")
            .setPage(SearchPageRequest.newBuilder().setPage(0).setSize(5).build())
            .build(),
        response);

    assertThat(response.values())
        .singleElement()
        .satisfies(
            page -> {
              assertThat(page.getCoursesCount()).isEqualTo(1);
              assertThat(page.getCourses(0).getName()).isEqualTo("Algorithms");
            });
  }

  @Test
  void reportsUnknownProfessorAsNotFound() {
    final UUID professorId = UUID.randomUUID();
    when(professorRepository.findById(professorId)).thenReturn(Optional.empty());
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Course> response =
        new RecordingStreamObserver<>();

    service.createCourse(
        CreateCourseRequest.newBuilder()
            .setName("Algorithms")
            .setRoom("A-1")
            .setProfessorId(professorId.toString())
            .build(),
        response);

    assertThat(response.error()).isInstanceOf(StatusRuntimeException.class);
    assertThat(((StatusRuntimeException) response.error()).getStatus().getCode())
        .isEqualTo(Status.Code.NOT_FOUND);
  }
}
