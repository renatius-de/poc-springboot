# GitHub Actions workflows

All workflows run on `ubuntu-latest`.

| Workflow | File | Triggers |
| --- | --- | --- |
| Build | `build.yml` | push and pull request to `main`/`master`, manual |
| CodeQL | `codeql.yml` | push and pull request to `main`/`master`, Mondays 04:23 UTC, manual |
| Sync AI Config | `sync-ai-config.yml` | 15th of each month 05:00 UTC, manual |

Build and CodeQL cancel in-progress runs of the same workflow and ref/PR (`concurrency`); Sync AI Config does not.

## Build

Single job `build` with `contents: read`:

1. Checkout with full history (`fetch-depth: 0`, needed by Sonar).
2. Set up Corretto JDK 25 with Gradle caching.
3. Cache `~/.sonar/cache` and `~/.gradle/caches`.
4. Run `./gradlew --no-daemon clean build sonar` with `GITHUB_TOKEN` and `SONAR_TOKEN`.
5. Upload every `**/build/` directory as the `gradle-build` artifact (7 days retention).

Required secret: `SONAR_TOKEN`. The Sonar quality gate is awaited (`sonar.qualitygate.wait=true` in
`build.gradle.kts`), so a failed gate fails the job.

## CodeQL

Job `analyze` (permissions `actions: read`, `contents: read`, `security-events: write`) runs CodeQL for `java` with
`build-mode: none` and category `/language:java`.

## Sync AI Config

Job `sync` (permissions `contents: write`, `pull-requests: write`) checks out `renatius-de/dotfiles` (sparse `ai`
directory, token `DOTFILES_TOKEN`, falling back to `github.token`), copies its `skills`, `instructions`, and `prompts`
directories into `.github/`, and opens or updates a pull request on branch `chore/sync-ai-config` with the label
`dependencies` using `peter-evans/create-pull-request`.

Optional secret: `DOTFILES_TOKEN`.
