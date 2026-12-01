import com.google.protobuf.gradle.*
import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    id("org.springframework.boot")
    id("com.google.protobuf")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-grpc-server")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui")
    implementation(project(":data"))
    implementation(project(":security"))
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")
    implementation("io.micrometer:micrometer-tracing-bridge-otel")
    implementation("io.opentelemetry.instrumentation:opentelemetry-instrumentation-annotations")
    runtimeOnly("io.opentelemetry:opentelemetry-exporter-otlp")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-mongodb")
    testImplementation("org.assertj:assertj-core")
    testImplementation("io.grpc:grpc-testing")
    testImplementation("io.grpc:grpc-inprocess")
    testImplementation(project(":test-utils"))
}

protobuf {
    val catalog = rootProject.extensions.getByType<VersionCatalogsExtension>().named("libs")
    protoc {
        artifact = "com.google.protobuf:protoc:${catalog.findVersion("google-protobuf").get().requiredVersion}"
    }
    plugins {
        id("grpc") {
            artifact = "io.grpc:protoc-gen-grpc-java:${catalog.findVersion("grpc-java").get().requiredVersion}"
        }
    }
}
