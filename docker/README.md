# Dockerfiles

One multi-stage Dockerfile per runnable application. The build context is the repository root, because the build
needs the whole Gradle multi-project.

| File | Module | `EXPOSE` |
| --- | --- | --- |
| `Dockerfile.rest` | `rest` | `8080` |
| `Dockerfile.grpc` | `grpc` | `9090 8081` |
| `Dockerfile.graphql` | `graphql` | `8084 8085` |

The files are identical except for the module name and the exposed ports.

## Stages

1. **build** (`amazoncorretto:25-alpine`): copies the repository, runs `./gradlew --no-daemon :<module>:bootJar -x test`,
   copies the non-`-plain` JAR to `app.jar`, and extracts it with `-Djarmode=layertools`.
2. **runtime** (`amazoncorretto:25-alpine`): installs `curl`, creates the system user and group `spring`, copies the
   `dependencies`, `spring-boot-loader`, `snapshot-dependencies`, and `application` layers, runs as `spring:spring`,
   and starts `java org.springframework.boot.loader.launch.JarLauncher`.

## Build and run

```bash
docker build -f docker/Dockerfile.rest -t poc-springboot-rest:local .
```

The same images are built by `deployment/run-tests.sh` (tags `poc-springboot-{rest,grpc,graphql}:local`) and by
`docker-compose.yml` in the repository root, which also starts PostgreSQL (`postgres:18-alpine`) and MongoDB
(`mongo:8`). See [../deployment/README.md](../deployment/README.md) for Kubernetes.

There is no `.dockerignore`, so the whole working tree (including local `build/` directories) is sent as build
context.
