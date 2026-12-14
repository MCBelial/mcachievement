---
name: add-gradle-module
description: Steps for adding a module, including a new platform module, to the MCAchievement build.
metadata:
  tags: agents/skill area/gradle
  related: "gradle-multi-project build-and-test"
  updated: "2026-12-14"
---

# Add a Gradle Module

Constraints this task must keep: [[gradle-multi-project|Gradle Multi-Project Rules]]
(module scoping, publishing and shading).

## When to Use

- A new Gradle module is added to the build.

## Steps

1. **Register it.** Add an `include` line to `settings.gradle`.
2. **Give it a build file.** Add the module's `build.gradle`; a module without one
   contributes nothing and still builds green.
3. **Scope its dependencies.** Give it its siblings with `compileOnly` and the server API
   with `compileOnly`, following the module scoping table.
4. **Tests.** Add `testImplementation project(':bukkit')` if it has tests, because
   `compileOnly` does not reach the test classpath.
5. **Publishing.** For a module that is published, add it to `publishedModules` in the root
   `mcengineBuild {}` block, never a `maven-publish` block of its own.
6. **For a platform module, also:**
   1. Add it to the `implementation` list and the `['spigotmc', 'papermc', 'foliamc']`
      `dependsOn` loop in `platforms/engine/build.gradle`.
   2. Add its source root to `PLATFORM_SOURCE_ROOTS` in
      `common/src/test/java/io/github/mcbelial/mcachievement/common/ArchitectureBoundaryTest.java`.
   3. Add a `ServerPlatform` constant, a marker class check in `detectPlatform()` and a case
      in `createScheduler()` in
      `platforms/engine/src/main/java/io/github/mcbelial/mcachievement/engine/MCAchievementEnginePlugin.java`.
   4. Give it its own `plugin.yml` under `src/main/resources/`.
7. **Confirm.** Run `./gradlew projects` and check the module is listed before moving on.
8. **Docs.** Add a row to the module table in `wiki/information/architecture.md`.

## Related

- [[gradle-multi-project|Gradle Multi-Project Rules]]
- [Build and Test mcachievement](../build-and-test/SKILL.md)
