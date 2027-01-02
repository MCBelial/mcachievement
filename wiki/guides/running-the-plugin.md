# Running the plugin

## Install

1. Build it — see [Building](building.md). The artifact is:

   ```
   build/libs/MCAchievement-<version>.jar
   ```

2. Drop that one file into your server's `plugins/` directory, next to
   [MCLibs](https://github.com/MCEngine/mclibs) 0.16.0 or newer. MCAchievement does not load
   without it.

3. Start the server. MCAchievement runs at once and keeps its data in a SQLite file in
   `plugins/MCAchievement/`. To use another storage, see
   [Accounts and storage](../information/accounts-and-storage.md#settings).

4. On success the log contains:

   ```
   MCAchievement is enabled. Third-party plugins can request
   io.github.mcbelial.mcachievement.common.MCAchievementProvider from the services manager.
   ```

## One jar, every server

There is nothing to choose and no second download: the same plugin class runs on SpigotMC,
PaperMC and Folia. `folia-supported: true` is declared in `plugin.yml`, because Folia refuses
to load a plugin without it.

## Version check

`/mcachievement version check` compares the running version with the newest `v{version}` tag of
[MCBelial/mcachievement](https://github.com/MCBelial/mcachievement) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcbelial.mcachievement.command.version`, which operators have by default.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/mcachievement ask <text>` | `mcbelial.mcachievement.command.ask` | Asks the AI one question or gives it one task. |
| `/mcachievement chat [text]` | `mcbelial.mcachievement.command.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions.
Changing settings also needs `mcbelial.mcachievement.command.settings`, which operators have.

## Event and audit log

MCAchievement writes what happens to the log of MCLibs. `/mcachievement log events` shows it, and `/mcachievement log audit` shows who changed what.
Both need `mcbelial.mcachievement.command.log`, which operators have. Whoever has it can also ask the AI, with `/mcachievement ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `achievement.unlocked` | event | A player unlocked an achievement, which one, and in which realm. |
| `achievement.progress` | event | A count passed a quarter of its goal. |
| `achievement.reward_granted` | event | A reward tool ran. |
| `achievement.reward_failed` | event | A reward tool refused or failed. |
| `achievement.definition_saved` | audit | An achievement was created or changed. |
| `achievement.definition_deleted` | audit | An achievement was deleted. |
| `achievement.revoked` | audit | An achievement was taken back from an account. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.

## Local development against a test server

Build with `./gradlew build` and copy
`build/libs/MCAchievement-<version>.jar` into the test server's `plugins/`
directory, replacing the previous MCAchievement jar.

## If the plugin does not enable

| Symptom | Cause |
|---|---|
| `UnknownDependencyException: MCLibs` | MCLibs is not installed. |
| `Could not start the achievement service; disabling.` | The service failed to assemble. The stack trace above it is the real error; the plugin disables itself rather than running half-initialised. |

## Using it from another plugin

Do not construct anything. Ask Bukkit's services manager:

```java
final RegisteredServiceProvider<MCAchievementProvider> registration =
        getServer().getServicesManager().getRegistration(MCAchievementProvider.class);

if (registration != null) {
    final MCAchievementProvider achievements = registration.getProvider();
    // ...
}
```

The full surface is in [API surface](../reference/api-surface.md).

## Achievements

A new server has none. Create them with commands or the AI, as [Achievements](achievements.md) says.
