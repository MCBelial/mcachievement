---
name: gradle-multi-project
description: Constraints on the six-module Gradle build — module scoping, the publishing gate, the silent no-build.gradle skip, and engine shading.
---

# Gradle multi-project rules

Constraints on the Gradle build. Six modules, one direction:

```
api  ←  common  ←  platforms:bukkit:core  ←  {papermc, foliamc}  ←  platforms:bukkit:engine
```

For what each module *does*, see [`repository.md`](repository.md). This file holds only
the constraints a change must not break.

## The module must have a `build.gradle`, or nothing happens

The root build opens `subprojects` with:

```groovy
if (!file('build.gradle').exists()) {
    return
}
```

This is what keeps the intermediate `platforms/` and `platforms/bukkit/` container
projects out of the build — Gradle creates an implicit project for every path segment in
an `include 'platforms:bukkit:core'` statement, and that project has no build file.

**A module without a `build.gradle` is skipped silently, not rejected.** It can sit on
disk, be listed in `settings.gradle`, and contribute nothing while the build stays green.
When a module behaves as if it does not exist, check for the build file first. Any new
module needs one, and `./gradlew projects` is how you confirm it registered.

## Module scoping

The scoping each module uses is deliberate. Do not promote a `compileOnly` to `api` or
`implementation` without a reason that survives review:

| Module | Sibling scoping | Server API | Why |
|---|---|---|---|
| `api` | none (leaf) | — | Published library, `java-library`. |
| `common` | `compileOnly project(':api')` | — | Must not drag `api` into consumers. |
| `platforms:bukkit:core` | `api` on `:api` and `:common` | `spigot-api` | The one re-exposer. Compiled against the API both Paper and Folia provide. |
| `platforms:bukkit:papermc` | `compileOnly` on all three | `paper-api` | Bundled into engine. |
| `platforms:bukkit:foliamc` | `compileOnly` on all three | `folia-api` | Bundled into engine. |
| `platforms:bukkit:engine` | `implementation` on all six | `folia-api` | The shaded artifact. |

* **Server platform APIs are ALWAYS `compileOnly`.** They are provided by the running
  server and must never be bundled.
* **The `compileOnly` rule applies to the shared modules, not only to platform APIs.**
  `papermc` and `foliamc` declare `api`, `common`, and `core` as `compileOnly` precisely
  because they are bundled into the universal jar. Promoting one ships a second copy of
  every class in the final artifact.
* **`compileOnly` does not reach the test classpath.** Each platform module therefore adds
  `testImplementation project(':platforms:bukkit:core')` explicitly — `core` is what
  re-exposes `api` and `common`. Removing that line breaks the platform tests'
  compilation, not the main one.
* **`engine` compiles against the Folia API only.** Folia declares the
  `org.spigotmc:spigot-api` capability and so provides every Bukkit, Paper, and Folia type
  the bundled schedulers reference. Declaring all three at once is a mutually exclusive
  capability conflict that Gradle rejects. Platform detection is runtime reflection, so no
  compile-time Paper or Spigot dependency is required.

## The Spigot snapshot fallback

`platforms/bukkit/core` compiles against `org.spigotmc:spigot-api`, which is a **rotating
snapshot** — a version can disappear from the repository between one build and the next.
The fallback is `io.papermc.paper:paper-api`, which is a superset of everything `core`
uses. The change is one line in `platforms/bukkit/core/build.gradle` and one entry in
`gradle/libs.versions.toml`. It is documented in the repository map as well, because a
build failure from a vanished snapshot looks like an unreachable repository.

## Publishing

* Only `api`, `common`, and `platforms:bukkit:core` reach GitHub Packages. The gate is a
  plain `return` in the root `subprojects` block, before `apply plugin: 'maven-publish'`.
  A module added below `core` inherits the skip and needs no change.
* `artifactId = "${rootProject.name}-${project.name}"` is **load-bearing**. Without it each
  publication would use the bare project name and all three would publish a colliding
  `io.github.mcbelial:api`, so a consumer could not depend on the core and an add-on at
  once. Do not remove or bypass the qualification.
* Credentials are read from the `GITHUB_ACTOR` and `GITHUB_TOKEN` environment variables.
  Never hardcode them — see `{shared}/rules/no-session-links.md` for the neighbouring rule
  and treat a secret as a hard failure to fix, not a style preference.

## Shading

* `platforms:bukkit:engine` is responsible for shading. It bundles `core`, `papermc`, and
  `foliamc` into one universal jar.
* All four platform modules set `jar { enabled = false }` and rely on `shadowJar` with
  `archiveClassifier.set('')` and `mergeServiceFiles()`.
* **Strictly exclude duplicate `plugin.yml` files.** The engine jar carries only its own
  descriptor: the rule keeps a file only when its path starts with engine's own
  `sourceSets.main.output.resourcesDir`, and excludes every copy pulled in from a
  dependency jar. The usual way to break this is a new resource whose name collides with
  one in a dependency jar — and the failure surfaces at server start, not at build time.
  Verify with `unzip -l <jar> | grep -c plugin.yml`, which must print `1`.
* The platform `shadowJar`s are wired as explicit `dependsOn` of engine's `compileJava`
  and `shadowJar`. They must stay explicit: the platforms disable their thin jar, so the
  shadow jar is the only artifact Gradle can supply, and task heuristics do not guarantee
  the order.
* **No relocations are configured.** The shadow is a plain
  `configurations = [project.configurations.runtimeClasspath]` merge. That is correct here
  because every bundled module is part of this plugin and is not shared with another
  plugin on the server. If a shaded dependency is ever added that *is* shared — a library
  another plugin also ships — it must be relocated, because today nothing is.

## Adding a module

In order: register it in `settings.gradle`; give it a `build.gradle` or it is skipped; give
it its siblings with `compileOnly` and the server API with `compileOnly`; add
`testImplementation project(':platforms:bukkit:core')` if it has tests; add it to engine's
`implementation` list and its `dependsOn` loop; add a `PLATFORM_SOURCE_ROOTS` row to the
architecture boundary test; add a scheduler branch to the engine's platform detection; and
ship its own `plugin.yml`. Confirm with `./gradlew projects` before moving on.
