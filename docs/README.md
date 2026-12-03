# Build process

The build is a Gradle 9.9.2 multi-project build written in Kotlin DSL (`settings.gradle.kts`, `build.gradle.kts`).
The Gradle Wrapper (`gradlew`, `gradle/wrapper/gradle-wrapper.properties`) pins the distribution and validates its URL.
`gradle/gradle-daemon-jvm.properties` sets the daemon toolchain to Java 25, and each module also uses a Java 25
toolchain.

| File | Purpose |
| --- | --- |
| `gradle/libs.versions.toml` | Gradle Version Catalog |
| `gradle.lockfile` | Dependency lock state |
| `gradle/verification-metadata.xml` | Dependency verification configuration (checksums and trusted PGP keys) |
| `gradle/verification-keyring.gpg`, `gradle/verification-keyring.keys` | Exported PGP keyring (binary and ASCII-armored listing) |

## Gradle Version Catalog

`gradle/libs.versions.toml` is the single place for versions of build plugins, quality tools (Checkstyle, PMD,
SpotBugs, PIT, Error Prone, NullAway), the gRPC/Protobuf toolchain, the Spring Boot and Spring Cloud BOMs, and a few
libraries. The root `build.gradle.kts` reads it as `libs` and passes the versions to every subproject. Module
`build.gradle.kts` files declare most dependencies without a version because the Spring Boot and Spring Cloud BOMs
manage them. To change a version, edit the catalog and then refresh the lock and verification files as described below.

## Dependency locking

The root `build.gradle.kts` enables `dependencyLocking { lockAllConfigurations() }`. The lock state is stored in
`gradle.lockfile` and is meant to be committed (see the header of the file). Regenerate it with:

```bash
./gradlew :dependencies --write-locks
```

## Dependency verification

`gradle/verification-metadata.xml` enables `verify-metadata` and `verify-signatures`. Artifacts are accepted if their
PGP signature matches a `trusted-key` entry (scoped to a group, module, or version) or if a checksum is recorded.
Two keys are listed under `ignored-keys` because they could not be downloaded from any key server. The keyring files
next to it contain the public keys so verification works without downloading them.

To update the metadata after a dependency change, use Gradle's standard options and review the diff before committing:

```bash
./gradlew --write-verification-metadata sha256,pgp --export-keys help
```

Run the resolution that triggered the failure (for example `build`) instead of `help` when new configurations must be
covered. Treat every new `trusted-key` as a trust decision and check that it belongs to the publisher.

## Quality tooling in the build

`check` depends on the tests, integration tests, Checkstyle (`checkstyle/google_checks.xml`), PMD (`pmd/`), CPD
(`cpdCheck`), SpotBugs, and PIT (`pitest`). The `sonar` task publishes the results to SonarCloud; see
[.github/workflows/README.md](../.github/workflows/README.md).
