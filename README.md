# poc-springboot

A Java 25, Spring Boot multi-module project with REST, gRPC, GraphQL, data, security, and reactive REST client modules.

## Prerequisites

- Java 25 (the Gradle Wrapper downloads the configured Gradle distribution)
- Docker, for Testcontainers-based integration tests

## Build and test

```bash
./gradlew clean build
```

`check` (and therefore `build`) runs unit tests, integration tests (`integrationTest` source set), Checkstyle
(`checkstyle/google_checks.xml`), PMD, CPD (`cpdCheck`), SpotBugs, and PIT mutation tests (`pitest`). Java compilation
also runs Error Prone with NullAway. Individual steps can be run on their own:

```bash
./gradlew test
./gradlew integrationTest
./gradlew checkstyleMain pmdMain spotbugsMain cpdCheck
```

Run the tests for an individual module:

```bash
./gradlew :rest:test
./gradlew :grpc:test
./gradlew :graphql:integrationTest
```

## Run an application

```bash
./gradlew :rest:bootRun
./gradlew :grpc:bootRun
./gradlew :graphql:bootRun
./gradlew :restclient:bootRun
```

The modules are:

- `restclient`: reactive REST client application
- `data`: shared persistence (JPA, MongoDB) and Flyway database migration code
- `security`: shared API key security for the REST, gRPC, and GraphQL applications
- `rest`: REST API
- `grpc`: gRPC API and protobuf code generation
- `graphql`: GraphQL API
- `test-utils`: shared test support for the other modules

Dockerfiles for `rest`, `grpc`, and `graphql` are described in [docker/README.md](docker/README.md);
`docker-compose.yml` starts them together with PostgreSQL and MongoDB. All applications use web port 8080 and
Actuator management port 8081 inside the container (`grpc` also serves gRPC on 9090); Compose publishes them on
host ports 8080/8081 (`rest`), 8090/8091/9090 (`grpc`), and 8100/8101 (`graphql`).

## Continuous integration and code analysis

The workflows are described in [.github/workflows/README.md](.github/workflows/README.md). The `Build` workflow
(`.github/workflows/build.yml`) runs `./gradlew --no-daemon clean build sonar` with JDK 25 on
pushes and pull requests to `main`/`master`. The `sonar` task sends the analysis, JaCoCo coverage, and the
Checkstyle, PMD, and SpotBugs reports to SonarCloud (organization `renatius-de`, project
`renatius-de_poc-springboot`) and waits for the quality gate, so a failing gate fails the build. It requires the
`SONAR_TOKEN` environment variable.

Dependency locking, the Gradle Version Catalog, and dependency verification are described in
[docs/README.md](docs/README.md).

See [deployment/README.md](deployment/README.md) for Kubernetes load testing and benchmarking.
