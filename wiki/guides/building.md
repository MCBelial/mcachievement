# Building

## Requirements

| | |
|---|---|
| JDK | Any JDK that can run Gradle. The **Java 25 toolchain is provisioned automatically** by the Foojay resolver — no JDK 25 install needed. |
| Gradle | **Do not install it.** Use the committed wrapper. |
| Network | Needed on the first build, to fetch dependencies and the toolchain. |
| `GITHUB_ACTOR`, `GITHUB_TOKEN` | The MCLibs libraries come from GitHub Packages. Any GitHub token with `read:packages` works for building; publishing needs `write:packages`. |

The wrapper is pinned to **Gradle 9.9.4**. Configuration cache, parallelism, and the build
cache are all enabled in `gradle.properties`.

## Commands

Run these from the repository root.

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles every module and runs the tests. The one to run before pushing. |
| `./gradlew test` | Tests only, across all modules. |
| `./gradlew :common:test` | The data-layer tests, including `ArchitectureBoundaryTest`. |
| `./gradlew :platforms:engine:shadowJar` | Builds the universal jar. |
| `./gradlew projects` | Lists the modules the build actually registered. |
| `./gradlew clean` | Deletes the **root** `build/` only — not each module's. |

Never invoke a system-installed `gradle`.

## Where the jar ends up

```
platforms/engine/build/libs/MCAchievement-<version>.jar    # built by shadowJar
```

This is the jar the Release workflow attaches to a GitHub release. To try a build on a
local test server, copy it into that server's `plugins/` directory.

## Publishing

`:api`, `:common`, `:bukkit` and `:tools` publish to GitHub Packages, configured by the convention
plugin. Credentials come from the environment — `GITHUB_ACTOR` and `GITHUB_TOKEN` — and are
never stored in the repository. A publish without them fails rather than publishing
anonymously.

The `artifactId` is qualified with the repository name (`mcachievement-api`,
`mcachievement-common`, `mcachievement-bukkit`, `mcachievement-tools`), so it never collides with another plugin's
`api`. Publishing runs in CI when a release pull request merges — see
[Releasing](releasing.md).

## A silent failure worth knowing about

`ArchitectureBoundaryTest` reads the *sources* of `bukkit` and `platforms`, which are not on
its class path. Without the `inputs.files(...)` declaration in `common/build.gradle`, Gradle
considers the test up to date after its first run and it stops catching violations.
`--rerun-tasks` hides this too, so run the plain command when you check it.

[Architecture](../information/architecture.md) covers how the modules fit together.
