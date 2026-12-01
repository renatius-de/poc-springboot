package de.renatius.poc.springboot.data.tracing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.lang.reflect.Method;

class WithSpanAspectTest {

  private final OpenTelemetry openTelemetry = mock();
  private final Tracer tracer = mock();
  private final SpanBuilder spanBuilder = mock();
  private final Span span = mock();
  private final Scope scope = mock();

  private WithSpanAspect aspect;

  @BeforeEach
  public void setUp() {
    when(openTelemetry.getTracer("de.renatius.poc.springboot")).thenReturn(tracer);
    when(tracer.spanBuilder("student.lookup")).thenReturn(spanBuilder);
    when(tracer.spanBuilder("TraceTarget.repositoryCall")).thenReturn(spanBuilder);
    when(spanBuilder.setSpanKind(SpanKind.SERVER)).thenReturn(spanBuilder);
    when(spanBuilder.setSpanKind(SpanKind.CLIENT)).thenReturn(spanBuilder);
    when(spanBuilder.startSpan()).thenReturn(span);
    when(span.makeCurrent()).thenReturn(scope);
    final StaticListableBeanFactory beanFactory =
        new StaticListableBeanFactory(java.util.Map.of("openTelemetry", openTelemetry));
    aspect = new WithSpanAspect(beanFactory.getBeanProvider(OpenTelemetry.class));
  }

  @Test
  void createsConfiguredSpanAndRecordsAnnotatedArguments() throws Throwable {
    final ProceedingJoinPoint joinPoint = mock();
    final Method method =
        TraceTarget.class.getMethod("annotated", String.class, String.class, String.class);
    final MethodSignature signature = mock();
    when(joinPoint.getSignature()).thenReturn(signature);
    when(signature.getMethod()).thenReturn(method);
    when(joinPoint.getArgs()).thenReturn(new Object[] {"42", "Ada", null});
    when(joinPoint.proceed()).thenReturn("result");

    assertThat(aspect.annotated(joinPoint)).isEqualTo("result");

    verify(tracer).spanBuilder("student.lookup");
    verify(spanBuilder).setSpanKind(SpanKind.SERVER);
    verify(span).setAttribute("app.student.id", "42");
    verify(span).setAttribute("app.fallbackName", "Ada");
    verify(span).end();
    verify(scope).close();
  }

  @Test
  void recordsFailureAndRethrowsTheOriginalException() throws Throwable {
    final ProceedingJoinPoint joinPoint = mock();
    final Method method =
        TraceTarget.class.getMethod("annotated", String.class, String.class, String.class);
    final MethodSignature signature = mock();
    final IllegalStateException failure = new IllegalStateException("repository unavailable");
    when(joinPoint.getSignature()).thenReturn(signature);
    when(signature.getMethod()).thenReturn(method);
    when(joinPoint.getArgs()).thenReturn(new Object[] {"42", "Ada", null});
    when(joinPoint.proceed()).thenThrow(failure);

    assertThatThrownBy(() -> aspect.annotated(joinPoint)).isSameAs(failure);

    verify(span).recordException(failure);
    verify(span).setStatus(StatusCode.ERROR, "repository unavailable");
    verify(span).end();
    verify(scope).close();
  }

  @Test
  void createsClientSpanForRepositoryCalls() throws Throwable {
    final ProceedingJoinPoint joinPoint = mock();
    final Method method = TraceTarget.class.getMethod("repositoryCall");
    final MethodSignature signature = mock();
    when(joinPoint.getSignature()).thenReturn(signature);
    when(signature.getMethod()).thenReturn(method);
    when(signature.getDeclaringType()).thenReturn(TraceTarget.class);
    when(signature.getName()).thenReturn("repositoryCall");
    when(joinPoint.getArgs()).thenReturn(new Object[0]);
    when(joinPoint.proceed()).thenReturn("repository-result");

    assertThat(aspect.repository(joinPoint)).isEqualTo("repository-result");

    verify(tracer).spanBuilder("TraceTarget.repositoryCall");
    verify(spanBuilder).setSpanKind(SpanKind.CLIENT);
    verify(span).end();
  }

  static class TraceTarget {

    @WithSpan(value = "student.lookup", kind = SpanKind.SERVER)
    public String annotated(
        @SpanAttribute("student.id") final String id,
        @SpanAttribute final String fallbackName,
        @SpanAttribute final String ignored) {
      return id + fallbackName + ignored;
    }

    public String repositoryCall() {
      return "repository-result";
    }
  }
}
