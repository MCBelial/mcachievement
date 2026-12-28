# mcachievement

An achievement system for Minecraft servers running **SpigotMC**, **PaperMC** or **Folia**.

One jar serves all three, so there is nothing to choose and no second download.

> **Status.** Achievements are defined in the settings, saved per player account
> to SQLite or the MCEngine central server, and awarded through the API or the MCAgents
> tools. Nothing is awarded by gameplay events yet, and the only commands are `ask`, `chat` and the version check. See
> [What is not built yet](wiki/information/overview.md#what-is-not-built-yet).

## Documentation

The full documentation is in [`wiki/`](wiki/).

| Start here | For |
|---|---|
| [Overview](wiki/information/overview.md) | What the project is, and its current limits. |
| [Architecture](wiki/information/architecture.md) | The modules and the storage boundary. |
| [Accounts and storage](wiki/information/accounts-and-storage.md) | Player accounts, SQLite, the central server, and defining achievements. |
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
The artifact is `build/libs/MCAchievement-<version>.jar`. Copy it into a
SpigotMC, PaperMC or Folia server's `plugins/` directory, next to
[MCLibs](https://github.com/MCEngine/mclibs) 0.14.0 or newer. Full instructions in
[Running the plugin](wiki/guides/running-the-plugin.md).

## Ask the AI

`/mcachievement ask <text>` asks the AI one question, and `/mcachievement chat` starts a conversation. The AI gets only the tools of MCAchievement that you
may use, so an answer costs few tokens. Operators can change settings this way too. It needs MCAgents and MCAgentsChat. See
[Ask the AI](wiki/guides/running-the-plugin.md#ask-the-ai) and [the settings](wiki/information/accounts-and-storage.md).

## Using it from another plugin

Depend on the `MCAchievement` plugin and ask the services manager for its provider — do not
construct anything:

```java
final RegisteredServiceProvider<MCAchievementProvider> registration =
        getServer().getServicesManager().getRegistration(MCAchievementProvider.class);
```

That class is `io.github.mcbelial.mcachievement.common.MCAchievementProvider`, the whole API.
Its functions are in [API surface](wiki/reference/api-surface.md).

## Skills

[`skills/`](skills/) holds one skill per job for developers of other plugins: list achievements, read progress, award and unload. An AI agent can follow each with that file alone.

## Facts

| | |
|---|---|
| Group | `io.github.mcbelial` |
| Language | Java 25 |
| Build | Gradle 9.9.4, multi-project, wrapper committed |
| Modules | `api`, `tools`, `common`, `bukkit` |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3 or 26.4, from one shaded jar |
| Build logic | [`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) 0.3.0 |

## Working with agents

Agents working in this repository start from [`AGENTS.md`](AGENTS.md).

## License

MCAchievement is open core. You may use, change and sell it under the
[MCBelial Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCBelial/mcachievement>.
[Read what this means](https://mcengine.github.io/license/).
