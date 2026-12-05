---
name: Build and Test mcachievement
description: Build every module, run the tests, build the universal jar and check it carries a single plugin.yml.
tags:
  - agents/skill
  - area/gradle
related:
  - "[[gradle-multi-project]]"
  - "[[repository-rules]]"
updated: 2026-12-05
---

# Build and Test mcachievement

Compile all modules, run the tests and produce the universal `MCAchievement-{version}.jar`.

## When to Use

- After any change to code, resources or Gradle files.

## Prerequisites

- The `GITHUB_ACTOR` and `GITHUB_TOKEN` environment variables, so `settings.gradle` can resolve the convention plugin. See [[gradle-multi-project]].
- Use `./gradlew` only, never a system `gradle`. Details for humans: `wiki/guides/building.md`.

## Steps

1. Build everything and run the tests.
   ```bash
   ./gradlew build
   ```
2. For a data-layer change, run the `common` tests, which include `ArchitectureBoundaryTest`.
   ```bash
   ./gradlew :common:test
   ```
3. Build the universal jar when resources or dependencies changed.
   ```bash
   ./gradlew :platforms:engine:shadowJar
   ```
4. Count the descriptors in the jar. It must print `1`.
   ```bash
   unzip -l platforms/engine/build/libs/MCAchievement-*.jar | grep -c plugin.yml
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- The `unzip` count is `1`. A second descriptor does not fail the build and surfaces at server start.
- `./gradlew projects` lists every module you expect.

## Troubleshooting

> [!failure] A module builds green and does nothing
> A module listed in `settings.gradle` without a `build.gradle` applying a plugin contributes no tasks. See [[repository-map#Silent traps]].

## Related

- [[gradle-multi-project|Gradle Multi-Project Rules]]
- [[repository-rules|Repository Rules]]
