package de.renatius.poc.springboot.grpc.support;

import io.grpc.stub.StreamObserver;

import java.util.ArrayList;
import java.util.List;

public final class RecordingStreamObserver<T> implements StreamObserver<T> {

  private final List<T> values = new ArrayList<>();
  private Throwable error;
  private boolean completed;

  @Override
  public void onNext(final T value) {
    values.add(value);
  }

  @Override
  public void onError(final Throwable throwable) {
    error = throwable;
  }

  @Override
  public void onCompleted() {
    completed = true;
  }

  public List<T> values() {
    return List.copyOf(values);
  }

  public Throwable error() {
    return error;
  }

  public boolean completed() {
    return completed;
  }
}
