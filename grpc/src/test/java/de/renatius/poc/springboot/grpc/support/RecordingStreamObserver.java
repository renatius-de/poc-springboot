package de.renatius.poc.springboot.grpc.support;

import io.grpc.stub.StreamObserver;

import java.util.ArrayList;
import java.util.List;

public final class RecordingStreamObserver<T> implements StreamObserver<T> {

  private final List<T> recordedValues = new ArrayList<>();
  private Throwable recordedError;
  private boolean finished;

  @Override
  public void onNext(final T value) {
    recordedValues.add(value);
  }

  @Override
  public void onError(final Throwable throwable) {
    recordedError = throwable;
  }

  @Override
  public void onCompleted() {
    finished = true;
  }

  public List<T> values() {
    return List.copyOf(recordedValues);
  }

  public Throwable error() {
    return recordedError;
  }

  public boolean completed() {
    return finished;
  }
}
