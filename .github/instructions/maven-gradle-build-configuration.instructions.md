---
name: maven-gradle-build-configuration
description: 'Guidance for maintaining Maven and Gradle build configuration'
applyTo: '**/pom.xml,**/build.gradle,**/build.gradle.kts,**/gradle/libs.versions.toml'
---

# Maven and Gradle Build Configuration

Apply these rules whenever editing a Maven or Gradle build definition or version catalog.

## Required behavior

- Follow build-system best practices and the project's established coding and formatting style.
- Declare versions through the project's appropriate indirection, such as Maven `<properties>`, Gradle version catalogs, or project/`extra` properties. Do not hard-code version literals inline.
- Keep related configuration together in cohesive sections.
- Keep configuration as simple as possible, but as complex as necessary to meet the build's requirements.
- Add only dependencies that are actually used by the project.
- Before removing a dependency that appears unused, ask the user for explicit confirmation. Do not remove it until confirmed.

## Validation

- Run the relevant build or checks after changing configuration, and inspect the diff for unintended changes.
