package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import org.junit.jupiter.api.Test;

class GrpcExceptionInterceptorTest {

  @Test
  void forwardsSuccessfulCallLifecycleToTheServiceListener() {
    final ServerCall<String, String> call = mock();
    final ServerCallHandler<String, String> next = mock();
    final ServerCall.Listener<String> delegate = mock();
    final Metadata headers = new Metadata();
    when(next.startCall(call, headers)).thenReturn(delegate);

    final ServerCall.Listener<String> listener =
        new GrpcExceptionInterceptor().interceptCall(call, headers, next);
    listener.onMessage("request");
    listener.onHalfClose();

    verify(delegate).onMessage("request");
    verify(delegate).onHalfClose();
  }

  @Test
  void convertsFailuresFromCallSetupAndListenerCallbacksToGrpcStatuses() {
    final ServerCall<String, String> call = mock();
    final ServerCallHandler<String, String> next = mock();
    final Metadata headers = new Metadata();
    when(next.startCall(call, headers)).thenThrow(new IllegalArgumentException("Invalid request"));

    assertThat(new GrpcExceptionInterceptor().interceptCall(call, headers, next)).isNotNull();
    verify(call)
        .close(
            argThat(status -> status.getCode() == Status.Code.INVALID_ARGUMENT),
            any(Metadata.class));

    final ServerCall.Listener<String> delegate = mock();
    doReturn(delegate).when(next).startCall(call, headers);
    doThrow(new IllegalStateException("Service failure")).when(delegate).onMessage("request");

    final ServerCall.Listener<String> listener =
        new GrpcExceptionInterceptor().interceptCall(call, headers, next);
    listener.onMessage("request");

    verify(call)
        .close(
            argThat(status -> status.getCode() == Status.Code.INTERNAL),
            any(Metadata.class));
  }

  @Test
  void ignoresAnAlreadyClosedCallWhileHandlingListenerFailures() {
    final ServerCall<String, String> call = mock();
    final ServerCallHandler<String, String> next = mock();
    final ServerCall.Listener<String> delegate = mock();
    final Metadata headers = new Metadata();
    when(next.startCall(call, headers)).thenReturn(delegate);
    doThrow(new IllegalArgumentException("Invalid request")).when(delegate).onHalfClose();
    doThrow(new IllegalStateException("Call already closed"))
        .when(call)
        .close(any(), any(Metadata.class));

    final ServerCall.Listener<String> listener =
        new GrpcExceptionInterceptor().interceptCall(call, headers, next);
    listener.onHalfClose();

    verify(call).close(any(), any(Metadata.class));
  }
}
