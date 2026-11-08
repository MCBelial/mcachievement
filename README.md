# mcachievement

An achievement system for Minecraft servers running **SpigotMC**, **PaperMC** or **Folia**.

One jar serves all three. The plugin identifies the server it is running on at enable time and
installs the matching scheduler, so there is nothing to choose and no second download.

> **Status: `0.1.0` — scaffold and contracts, not a finished plugin.** The module graph,
> scheduler abstraction, cached data layer, storage boundary, and public API all exist and
> are tested. There is no achievement content yet and no persistent storage, so nothing is
> awarded by gameplay and progress is lost on restart. See
> [What is not built yet](wiki/information/overview.md#what-is-not-built-yet).

## Documentation

The full documentation is in [`wiki/`](wiki/), routed from
[`.agents/index/project-wiki-index.md`](.agents/index/project-wiki-index.md).

| Start here | For |
|---|---|
| [Overview](wiki/information/overview.md) | What the project is, and its current limits. |
| [Architecture](wiki/information/architecture.md) | The modules, scheduling, and the storage boundary. |
| [Accounts and storage](wiki/information/accounts-and-storage.md) | MCIdentity accounts, SQLite, and defining achievements. |
| [Building](wiki/guides/building.md) | Commands, the shaded jar, and two silent build failures. |
| [Running the plugin](wiki/guides/running-the-plugin.md) | Installing on a server, and troubleshooting enable. |
| [Releasing](wiki/guides/releasing.md) | How CI publishes and releases a version. |
| [API surface](wiki/reference/api-surface.md) | Calling achievements from your own plugin. |
| [AI tools](wiki/reference/ai-tools.md) | The MCAgents tools, when MCAgents is installed. |

## Quick start

```bash
./gradlew build
```

The artifact is `platforms/engine/build/libs/MCAchievement-<version>.jar`. Copy it into a
SpigotMC, PaperMC or Folia server's `plugins/` directory. Full instructions in
[Running the plugin](wiki/guides/running-the-plugin.md).

## Using it from another plugin

Depend on the `MCAchievement` plugin and ask the services manager for its provider — do not
construct anything:

```java
final RegisteredServiceProvider<MCAchievementProvider> registration =
        getServer().getServicesManager().getRegistration(MCAchievementProvider.class);
```

The provider's full surface is in [API surface](wiki/reference/api-surface.md).

## Facts

| | |
|---|---|
| Coordinates | `io.github.mcbelial`, version `0.1.0` |
| Language | Java 25 |
| Build | Gradle 9.5.0, multi-project, wrapper committed |
| Modules | `api`, `tools`, `common`, `bukkit`, `platforms:{spigotmc,papermc,foliamc,engine}` |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded jar |
| Build logic | [`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) 0.1.0 |

## Contributing

This repository is developed with the LXAgents instruction set, resolved over the
`lxagents-shared-instruction` connector rather than vendored. The conventions a contributor
or an agent needs are declared in [AGENTS.md](AGENTS.md): branching, commits, pull requests,
task workflow, and the placement rules for every file.

Agent-facing knowledge — operating context, build constraints, task state — lives under
[`.agents/`](.agents/index/root-index.md) and is not duplicated in `wiki/`. Facts live
once, in `wiki/`.