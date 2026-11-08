# Building

## Requirements

| | |
|---|---|
| JDK | Any JDK that can run Gradle. The **Java 25 toolchain is provisioned automatically** by the Foojay resolver — no JDK 25 install needed. |
| Gradle | **Do not install it.** Use the committed wrapper. |
| Network | Needed on the first build, to fetch dependencies, the toolchain and the convention plugin. |
| `GITHUB_ACTOR`, `GITHUB_TOKEN` | Needed to resolve the [MCEngine convention plugin](https://github.com/MCEngine/gradle-plugin) from GitHub Packages, and to publish. Any GitHub token with `read:packages` works for building. |

The wrapper is pinned to **Gradle 9.5.0**. Configuration cache, parallelism, and the build
cache are all enabled in `gradle.properties`.

## Commands

Run these from the repository root.

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles every module and runs the tests. The one to run before pushing. |
| `./gradlew test` | Tests only, across all modules. |
| `./gradlew :common:test` | The data-layer tests, including `ArchitectureBoundaryTest`. |
| `./gradlew :platforms:engine:shadowJar` | Builds the universal jar. |
| `./gradlew :platforms:engine:exportJar` | Copies the jar to the root `build/`, and to a test server when `ENGINE_PLUGIN_JAR_PATH` is set. Runs automatically as `build.finalizedBy`. |
| `./gradlew projects` | Lists the modules the build actually registered. |
| `./gradlew clean` | Deletes the **root** `build/` only — not each module's. |

Never invoke a system-installed `gradle`.

## Where the jar ends up

```
platforms/engine/build/libs/MCAchievement-<version>.jar    # built by shadowJar
build/MCAchievement-<version>.jar                                 # copied there by exportJar
```

`exportJar` also copies to `$ENGINE_PLUGIN_JAR_PATH/plugins/` when that variable points at
an existing directory, which is how a local test server picks up a rebuild:

```bash
export ENGINE_PLUGIN_JAR_PATH=/path/to/test-server/plugins
./gradlew build
```

## Check the shaded jar before shipping it

The build does **not** fail when the jar ends up with two descriptors. That surfaces at
server start instead, so check it by hand after any change to resources or dependencies:

```bash
unzip -l platforms/engine/build/libs/MCAchievement-*.jar | grep -c plugin.yml
```

It must print `1`. The usual way to break it is a new resource whose name collides with one
in a dependency jar.

## Confirming a new module registered

`platforms` is a container project with no `build.gradle`. A new module needs a
`settings.gradle` line **and** a `build.gradle` that applies a plugin, or it contributes no
tasks while the build stays green. Confirm with:

```bash
./gradlew projects
```

## Publishing

`:api`, `:common`, and `:bukkit` publish to GitHub Packages, configured by the convention
plugin. Credentials come from the environment — `GITHUB_ACTOR` and `GITHUB_TOKEN` — and are
never stored in the repository. A publish without them fails rather than publishing
anonymously.

The `artifactId` is qualified with the repository name (`mcachievement-api`,
`mcachievement-common`, `mcachievement-bukkit`), so it never collides with another plugin's
`api`. Publishing runs in CI when a release pull request merges — see
[Releasing](releasing.md).

## Two silent failures worth knowing about

Both produce a green build that is lying.

* **The architecture boundary test goes UP-TO-DATE and stops catching violations** if the
  `inputs.files(...)` declaration is lost from `common/build.gradle`. It reads the platform
  modules' *sources*, which are not on its compile classpath, so Gradle has no other way to
  know they changed. Without those inputs the test passes by not running.
  `--rerun-tasks` masks this too — run the plain command when you are checking it.
* **A new platform module is picked up by the Gradle `fileTree` glob but not by the test**,
  which reads an explicit `PLATFORM_SOURCE_ROOTS` array. The test goes stale and passes,
  having read nothing. `everyPlatformModuleIsCovered` fails on exactly this, and the fix is
  a row in that array plus a matching entry to the `inputs.files` declaration.

## Where the traps live

Agent-facing build constraints — module boundaries, threading rules, dependency
scoping — are written for agents under `.agents/rules/`, and are not duplicated here.
[Architecture](../information/architecture.md) covers what a human contributor needs.