---
name: Gradle Multi-Project Rules
description: Constraints on the MCAchievement Gradle build, covering the convention plugin, module scoping, publishing and engine shading.
---

# Gradle multi-project rules

Constraints on the Gradle build. Eight modules, one direction — the layout every plugin in
the family uses:

```
api  ←  common  ←  bukkit  ←  {spigotmc, papermc, foliamc}  ←  platforms:engine
api  ←  tools   ←  bukkit (compileOnly), engine (implementation)
```

For what each module *does*, see [`repository.md`](repository.md). This file holds only
the constraints a change must not break.

## The convention plugin owns the shared logic

The root `build.gradle` applies `io.github.mcengine.build-logic` (MCEngine/gradle-plugin)
and nothing else unless a value differs from its defaults. It sets the group and version
from `gradle.properties`, Maven Central, the Java 25 toolchain, UTF-8, GitHub Packages
publishing, and puts Shadow on the build classpath.

* **Never give `com.gradleup.shadow` a version** in a module. The convention plugin supplies
  it; a version in a module conflicts with the one already on the classpath.
* **Never re-add a root `subprojects {}` or `allprojects {}` block.** What it would hold is
  the plugin's job; change it in MCEngine/gradle-plugin instead.
* `settings.gradle` resolves the plugin from
  `https://maven.pkg.github.com/MCEngine/gradle-plugin` with `GITHUB_ACTOR` /
  `GITHUB_TOKEN`. A build without those cannot resolve it.

## Module scoping

The scoping each module uses is deliberate. Do not promote a `compileOnly` to `api` or
`implementation` without a reason that survives review:

| Module | Sibling scoping | Server API | Why |
|---|---|---|---|
| `api` | none (leaf) | — | Published library, `java-library`. |
| `common` | `compileOnly project(':api')` | — | Must not drag `api` into consumers. |
| `tools` | `compileOnly project(':api')` | — | Pure Java MCAgents tools; no MCAgents compile dependency. |
| `bukkit` | `api` on `:api` and `:common`, `compileOnly` on `:tools` | `spigot-api` 26.3 | The one re-exposer; the surface every server provides. |
| `platforms:spigotmc` | `compileOnly` on all three | `spigot-api` 26.3 | Bundled into engine. |
| `platforms:papermc` | `compileOnly` on all three | `paper-api` 26.3 | Bundled into engine. |
| `platforms:foliamc` | `compileOnly` on all three | `folia-api` 26.3 | Bundled into engine. |
| `platforms:engine` | `implementation` on all seven | `folia-api` 26.3 | The shaded artifact. |

* **Server platform APIs are ALWAYS `compileOnly`.** They are provided by the running
  server and must never be bundled.
* **The `compileOnly` rule applies to the shared modules too.** The platform modules
  declare `api`, `common`, and `bukkit` as `compileOnly` precisely because they are bundled
  into the universal jar. Promoting one ships a second copy of every class in it.
* **`compileOnly` does not reach the test classpath.** Each platform module therefore adds
  `testImplementation project(':bukkit')` explicitly.
* **`engine` compiles against the Folia API only.** Folia declares the
  `org.spigotmc:spigot-api` capability and so provides every Bukkit, Paper, and Folia type
  the bundled schedulers reference. Declaring all three at once is a mutually exclusive
  capability conflict that Gradle rejects. Platform detection is runtime reflection.

## Publishing

* `api`, `common`, and `bukkit` reach GitHub Packages — the convention plugin's default
  `publishedModules` — and `tools`, added in the root `mcengineBuild {}` block. A module added to that list needs the line in the root
  `mcengineBuild {}` block, never a `maven-publish` block of its own.
* The artifactId is `${rootProject.name}-${project.name}` (`mcachievement-api`, …), set by
  the plugin, so it never collides with another plugin's `api`.
* Credentials are read from `GITHUB_ACTOR` and `GITHUB_TOKEN`. Never hardcode them.
* Publishing runs in CI when a `release/{version}` pull request merges, not by hand.

## Shading

* `platforms:engine` is responsible for shading. It bundles `bukkit`, `tools`, `spigotmc`,
  `papermc`, and `foliamc` into one universal jar.
* All four platform modules set `jar { enabled = false }` and rely on `shadowJar` with
  `archiveClassifier.set('')` and `mergeServiceFiles()`.
* **Strictly exclude duplicate `plugin.yml` and `config.yml` files.** The engine jar keeps
  a file only when its path starts with engine's own `sourceSets.main.output.resourcesDir`.
  The failure surfaces at server start, not at build time. Verify with
  `unzip -l <jar> | grep -c plugin.yml`, which must print `1`.
* The platform `shadowJar`s are wired as explicit `dependsOn` of engine's `compileJava`
  and `shadowJar`. They must stay explicit.
* **No relocations are configured.** Every bundled module is part of this plugin. A shaded
  third-party library another plugin also ships must be relocated; today there is none —
  database drivers come from the plugin.yml `libraries` section instead.

## Adding a module

In order: register it in `settings.gradle`; give it a `build.gradle`; give it its siblings
with `compileOnly` and the server API with `compileOnly`; add `testImplementation
project(':bukkit')` if it has tests; for a platform, add it to engine's `implementation`
list and its `dependsOn` loop, add a `PLATFORM_SOURCE_ROOTS` row to the architecture
boundary test, a branch to the engine's platform detection, and its own `plugin.yml`.
Confirm with `./gradlew projects` before moving on.
