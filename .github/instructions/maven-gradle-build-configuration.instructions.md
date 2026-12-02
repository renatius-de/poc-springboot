---
name: maven-gradle-build-configuration
description: 'Keep Maven and Gradle build configuration consistent, minimal, and maintainable.'
applyTo: '**/pom.xml,**/*.gradle,**/*.gradle.kts,**/settings.gradle,**/settings.gradle.kts,**/gradle.properties,**/*.versions.toml,**/gradle-wrapper.properties,**/maven-wrapper.properties'
---

# Maven and Gradle Build Configuration

## Scope

Use when editing Maven POMs, Gradle build and settings scripts, build properties, version catalogs, or wrapper configuration. Follow more specific repository guidance for dependency updates.

## Required behavior

- Inspect the relevant build files and existing parent, BOM, plugin-management, property, catalog, and wrapper configuration before making changes. Follow the project's build-tool version, DSL, conventions, and formatting.
- Keep dependency and plugin versions in the project's existing Maven properties or dependency management, Gradle properties or version catalog, or other established central mechanism. Do not hardcode a version inline when an applicable central entry exists; add a central entry when that is the project's convention. Use an inline version only when no applicable central mechanism exists and the project convention supports it.
- Group related configuration into cohesive sections, preserving the file's established organization. Keep the configuration as simple as possible without omitting what the build requires.
- Add dependencies only when required by production code, tests, or build configuration; confirm their use and declare them in the appropriate scope or configuration.
- Do not remove a dependency because it appears unused or obsolete without first presenting the evidence and explicitly asking the user whether it should be removed.
- Preserve existing dependency scopes, plugin behavior, repositories, wrapper settings, lockfiles, and verification controls unless the request requires changing them. Avoid unrelated build changes and unapproved migrations.

## Validation

- Use the project's wrapper and established checks to validate the affected module or build. Report checks that could not be run and any unresolved build or dependency issues.
- Review the final diff for unnecessary dependencies, inline versions where central management applies, formatting drift, and unrelated changes.
