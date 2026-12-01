package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.renatius.poc.springboot.grpc.v1.Student;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class GrpcErrorSupportTest {

  @Test
  void validatesTextAndUuidInputs() {
    final UUID id = UUID.randomUUID();

    assertThat(GrpcErrorSupport.requireText("Ada", "first_name")).isEqualTo("Ada");
    assertThat(GrpcErrorSupport.parseUuid(id.toString(), "id")).isEqualTo(id);
    assertThatThrownBy(() -> GrpcErrorSupport.requireText(" ", "first_name"))
        .isInstanceOf(StatusRuntimeException.class)
        .extracting(error -> ((StatusRuntimeException) error).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
    assertThatThrownBy(() -> GrpcErrorSupport.parseUuid("invalid", "id"))
        .isInstanceOf(StatusRuntimeException.class)
        .extracting(error -> ((StatusRuntimeException) error).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
    assertThat(GrpcErrorSupport.notFound("Student", id).getStatus().getDescription())
        .contains("Student")
        .contains(id.toString());
  }

  @Test
  void sendsSuccessfulResultAndCompletesObserver() {
    final RecordingStreamObserver<Student> observer = new RecordingStreamObserver<>();
    final Student result = Student.newBuilder().setFirstName("Ada").build();

    GrpcErrorSupport.execute(observer, () -> result);

    assertThat(observer.values()).containsExactly(result);
    assertThat(observer.completed()).isTrue();
    assertThat(observer.error()).isNull();
  }

  @Test
  void reportsSupplierFailureAsInvalidArgument() {
    final RecordingStreamObserver<Student> observer = new RecordingStreamObserver<>();

    GrpcErrorSupport.execute(
        observer, () -> {
          throw new IllegalArgumentException("Invalid student");
        });

    assertThat(observer.values()).isEmpty();
    assertThat(observer.error()).isInstanceOf(StatusRuntimeException.class);
    assertThat(((StatusRuntimeException) observer.error()).getStatus().getCode())
        .isEqualTo(Status.Code.INVALID_ARGUMENT);
  }
}
