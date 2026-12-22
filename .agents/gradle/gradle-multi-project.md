---
name: Gradle Multi-Project Rules
description: "Constraints on the mcachievement Gradle build: the convention plugin, module scoping, publishing and engine shading."
tags:
  - agents/domain
  - area/gradle
related:
  - "[[repository-rules]]"
  - "[Add a Gradle Module](../skills/add-gradle-module/SKILL.md)"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
  - common/build.gradle
  - tools/build.gradle
updated: 2026-12-22
---

# Gradle Multi-Project Rules

The constraints a build change must not break. Five modules, one direction:

```
api  ←  common  ←  bukkit  ←  platforms:engine
api  ←  tools   ←  bukkit (compileOnly), engine (bundled)
```

For what each module *does*, see [[repository-rules|Repository Rules]].

## The convention plugin owns the shared logic

The root `build.gradle` applies `io.github.mcengine.build-logic` 0.3.0 from the Gradle
Plugin Portal and sets `mcengineBuild.pluginName` and, for the MCLibs libraries,
`packageRepositories`. The plugin supplies group and version, the
toolchain, UTF-8, the repositories, the server APIs, JUnit, the jar names, the `plugin.yml`
expansion, publishing and the shaded engine jar.

* **Never re-add a root `subprojects {}` or `allprojects {}` block.** What it would hold is
  the plugin's job; change it in MCEngine/gradle-plugin instead.
* **A module's `build.gradle` holds only the dependencies it adds.** A module with none has no
  build file: `platforms/engine`.

## Module scoping

| Module | Sibling scoping | Server API | Declared in |
|---|---|---|---|
| `api` | none (leaf) | none | `api/build.gradle` |
| `common` | `compileOnly project(':api')` | none | `common/build.gradle` |
| `tools` | `compileOnly project(':api')` | none | `tools/build.gradle` |
| `bukkit` | `api` on `:api` and `:common`, `compileOnly` on `:tools` | `spigot-api` | convention plugin |
| `platforms:engine` | bundles the other four | `folia-api` | convention plugin |

* **What the running server provides is ALWAYS `compileOnly`** and never bundled. The
  convention plugin puts a module's `compileOnly` dependencies on its test class path too.
* **The MCLibs libraries (`plugin-libs-*`) are `compileOnly`** in the modules that use them:
  the MCLibs plugin provides them, see [[0007-shared-code-from-mclibs]].
* Do not promote a `compileOnly` to `api` or `implementation` without a reason that survives
  review: `common` and `tools` must not drag `api` into the engine jar twice.

## Publishing

* `api`, `common` and `bukkit` reach GitHub Packages by the convention plugin's default, and
  `tools` through `publishedModules.add('tools')` in the root `mcengineBuild {}` block. Never
  add a `maven-publish` block to a module.
* The artifactId is `mcachievement-{module}`.
* Credentials are read from `GITHUB_ACTOR` and `GITHUB_TOKEN`. Every build needs them, to
  resolve the MCLibs libraries. Never hardcode them.
* Publishing runs in CI when a `release/{version}` pull request merges, not by hand.

## Shading

* `platforms:engine` bundles the four other modules into `MCAchievement-{version}.jar`, with
  its own `plugin.yml` and `config.yml`. No other module has a file of those names.
* **No relocations are configured.** Every bundled module is part of this plugin, and database
  drivers come from the `plugin.yml` `libraries` section instead.

## Adding a module

Follow the [Add a Gradle Module](../skills/add-gradle-module/SKILL.md) skill.
