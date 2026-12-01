package de.renatius.poc.springboot.security;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.GlobalServerInterceptor;

@GlobalServerInterceptor
@ConditionalOnProperty(
    prefix = "app.security",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true)
@RequiredArgsConstructor
public class ApiKeyGrpcInterceptor implements ServerInterceptor {
  private static final Metadata.Key<String> API_KEY =
      Metadata.Key.of("X-API-Key", Metadata.ASCII_STRING_MARSHALLER);

  private final ApiKeyProperties properties;

  @Override
  public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
      final ServerCall<ReqT, RespT> call,
      final Metadata headers,
      final ServerCallHandler<ReqT, RespT> next) {
    final String configuredApiKey = properties.apiKey();
    final String requestApiKey = headers.get(API_KEY);
    if (configuredApiKey == null
        || configuredApiKey.isBlank()
        || !configuredApiKey.equals(requestApiKey)) {
      call.close(
          Status.UNAUTHENTICATED.withDescription("A valid X-API-Key is required"), new Metadata());
      return new ServerCall.Listener<>() {};
    }
    return next.startCall(call, headers);
  }
}
