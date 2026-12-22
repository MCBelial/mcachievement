# mcachievement

An achievement system for Minecraft servers running **SpigotMC**, **PaperMC** or **Folia**.

One jar serves all three, so there is nothing to choose and no second download.

> **Status: `0.2.0`.** Achievements are defined in `config.yml`, saved to SQLite per
> player account, and awarded through the API or the MCAgents
> tools. Nothing is awarded by gameplay events yet and there are no commands. See
> [What is not built yet](wiki/information/overview.md#what-is-not-built-yet).

## Documentation

The full documentation is in [`wiki/`](wiki/).

| Start here | For |
|---|---|
| [Overview](wiki/information/overview.md) | What the project is, and its current limits. |
| [Architecture](wiki/information/architecture.md) | The modules and the storage boundary. |
| [Accounts and storage](wiki/information/accounts-and-storage.md) | Player accounts, SQLite, and defining achievements. |
| [Building](wiki/guides/building.md) | Commands, the shaded jar, and a silent build failure. |
| [Running the plugin](wiki/guides/running-the-plugin.md) | Installing on a server, and troubleshooting enable. |
| [Releasing](wiki/guides/releasing.md) | How CI publishes and releases a version. |
| [API surface](wiki/reference/api-surface.md) | Calling achievements from your own plugin. |
| [AI tools](wiki/reference/ai-tools.md) | The MCAgents tools, when MCAgents is installed. |

## Quick start

```bash
./gradlew build
```

Set `GITHUB_ACTOR` and `GITHUB_TOKEN` first: the MCLibs libraries come from GitHub Packages.
The artifact is `platforms/engine/build/libs/MCAchievement-<version>.jar`. Copy it into a
SpigotMC, PaperMC or Folia server's `plugins/` directory, next to
[MCLibs](https://github.com/MCEngine/plugin-libs) 0.1.0 or newer. Full instructions in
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
| Coordinates | `io.github.mcbelial`, version `0.2.0` |
| Language | Java 25 |
| Build | Gradle 9.5.0, multi-project, wrapper committed |
| Modules | `api`, `tools`, `common`, `bukkit`, `platforms:engine` |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded jar |
| Build logic | [`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) 0.3.0 |

## Working with agents

Agents working in this repository start from [`AGENTS.md`](AGENTS.md).
