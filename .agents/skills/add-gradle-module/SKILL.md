---
name: add-gradle-module
description: Steps for adding a module to the MCAchievement build.
metadata:
  tags: agents/skill area/gradle
  related: "gradle-multi-project build-and-test"
  updated: "2026-12-24"
---

# Add a Gradle Module

Constraints this task must keep: never add a root `subprojects {}` block or a `maven-publish`
block, and keep what the server provides `compileOnly`.

## When to Use

- A new Gradle module is added to the build.

## Steps

1. **Register it.** Add an `include` line to `settings.gradle`.
2. **Scope its dependencies.** Add a `build.gradle` with its siblings, and whatever the server
   provides, as `compileOnly`. Leave the file out when there is nothing to declare: the
   convention plugin configures the module either way, as long as it has a `src` folder.
3. **Bundle it.** The convention plugin bundles only `api`, `common`, `tools` and `bukkit` into
   the server jar. Any other module needs `bundledModules project(':{module}')` in
   `bukkit/build.gradle`, which keeps it out of the published `bukkit` library.
4. **Publishing.** For a module that is published, add it to `publishedModules` in the root
   `mcengineBuild {}` block, never a `maven-publish` block of its own.
5. **Confirm.** Run `./gradlew projects`, then `./gradlew build` (needs `GITHUB_ACTOR` and `GITHUB_TOKEN`), and check that the classes are
   in the server jar.
6. **Docs.** Add a row to the module tables in `wiki/information/architecture.md` and
   `.agents/gradle/gradle-multi-project.md`.

## Related

- [[gradle-multi-project|Gradle Multi-Project Rules]]
- [Build and Test mcachievement](../build-and-test/SKILL.md)
