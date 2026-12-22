---
name: add-gradle-module
description: Steps for adding a module to the MCAchievement build.
metadata:
  tags: agents/skill area/gradle
  related: "gradle-multi-project build-and-test"
  updated: "2026-12-22"
---

# Add a Gradle Module

Constraints this task must keep: [[gradle-multi-project|Gradle Multi-Project Rules]]
(module scoping, publishing and shading).

## When to Use

- A new Gradle module is added to the build.

## Steps

1. **Register it.** Add an `include` line to `settings.gradle`.
2. **Scope its dependencies.** Add a `build.gradle` with its siblings, and whatever the server
   provides, as `compileOnly`. Leave the file out when there is nothing to declare: the
   convention plugin configures the module either way, as long as it has a `src` folder.
3. **Bundle it.** The convention plugin bundles only `api`, `common`, `tools` and `bukkit` into
   the engine jar. Any other module needs `implementation project(':{module}')` in a
   `platforms/engine/build.gradle`.
4. **Publishing.** For a module that is published, add it to `publishedModules` in the root
   `mcengineBuild {}` block, never a `maven-publish` block of its own.
5. **Confirm.** Run `./gradlew projects`, then `./gradlew build`, and check that the classes are
   in the engine jar.
6. **Docs.** Add a row to the module tables in `wiki/information/architecture.md` and
   [[gradle-multi-project]].

## Related

- [[gradle-multi-project|Gradle Multi-Project Rules]]
- [Build and Test mcachievement](../build-and-test/SKILL.md)
