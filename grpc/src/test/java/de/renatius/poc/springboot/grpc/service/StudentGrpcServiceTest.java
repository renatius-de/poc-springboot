package de.renatius.poc.springboot.grpc.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.mapper.StudentMapper;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.grpc.mapper.AcademicGrpcMapper;
import de.renatius.poc.springboot.grpc.support.RecordingStreamObserver;
import de.renatius.poc.springboot.grpc.v1.CreateStudentRequest;
import de.renatius.poc.springboot.grpc.v1.DeleteStudentRequest;
import de.renatius.poc.springboot.grpc.v1.GetStudentRequest;
import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SearchStudentsRequest;
import de.renatius.poc.springboot.grpc.v1.UpdateStudentRequest;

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
class StudentGrpcServiceTest {

  @Mock private StudentRepository repository;

  private StudentGrpcService service;

  @BeforeEach
  public void setUp() {
    service =
        new StudentGrpcService(
            repository,
            Mappers.getMapper(StudentMapper.class),
            Mappers.getMapper(AcademicGrpcMapper.class));
  }

  @Test
  void createsGetsUpdatesAndDeletesStudents() {
    final UUID id = UUID.randomUUID();
    final Student student = Student.builder().id(id).firstName("Ada").lastName("Lovelace").build();
    when(repository.save(any(Student.class))).thenReturn(student);
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Student> created =
        new RecordingStreamObserver<>();

    service.createStudent(
        CreateStudentRequest.newBuilder().setFirstName("Ada").setLastName("Lovelace").build(),
        created);

    assertThat(created.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getId()).isEqualTo(id.toString()));
    assertThat(created.completed()).isTrue();

    when(repository.findById(id)).thenReturn(Optional.of(student));
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Student> loaded =
        new RecordingStreamObserver<>();
    service.getStudent(GetStudentRequest.newBuilder().setId(id.toString()).build(), loaded);
    assertThat(loaded.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getFirstName()).isEqualTo("Ada"));

    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Student> updated =
        new RecordingStreamObserver<>();
    service.updateStudent(
        UpdateStudentRequest.newBuilder()
            .setId(id.toString())
            .setFirstName("Augusta")
            .setLastName("Lovelace")
            .build(),
        updated);
    assertThat(updated.values())
        .singleElement()
        .satisfies(value -> assertThat(value.getFirstName()).isEqualTo("Augusta"));

    final RecordingStreamObserver<Empty> deleted = new RecordingStreamObserver<>();
    service.deleteStudent(DeleteStudentRequest.newBuilder().setId(id.toString()).build(), deleted);
    assertThat(deleted.values()).hasSize(1);
    verify(repository).delete(student);
  }

  @SuppressWarnings("unchecked")
  @Test
  void searchesStudentsAndMapsPagination() {
    final Student student = Student.builder().firstName("Ada").lastName("Lovelace").build();
    when(repository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(student), PageRequest.of(0, 5), 1));
    final RecordingStreamObserver<
            de.renatius.poc.springboot.grpc.v1.SearchStudentsResponse>
        response = new RecordingStreamObserver<>();

    service.searchStudents(
        SearchStudentsRequest.newBuilder()
            .setFirstName("Ada")
            .setPage(SearchPageRequest.newBuilder().setPage(0).setSize(5).build())
            .build(),
        response);

    assertThat(response.values())
        .singleElement()
        .satisfies(
            page -> {
              assertThat(page.getStudentsCount()).isEqualTo(1);
              assertThat(page.getStudents(0).getFirstName()).isEqualTo("Ada");
            });
  }

  @Test
  void reportsInvalidInputThroughTheObserver() {
    final RecordingStreamObserver<de.renatius.poc.springboot.grpc.v1.Student> response =
        new RecordingStreamObserver<>();

    service.createStudent(
        CreateStudentRequest.newBuilder().setFirstName(" ").setLastName("Lovelace").build(),
        response);

    assertThat(response.error()).isInstanceOf(StatusRuntimeException.class);
    assertThat(((StatusRuntimeException) response.error()).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
    assertThat(response.values()).isEmpty();
  }
}
