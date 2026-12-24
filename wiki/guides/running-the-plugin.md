# Running the plugin

## Install

1. Build it — see [Building](building.md). The artifact is:

   ```
   platforms/engine/build/libs/MCAchievement-<version>.jar
   ```

2. Drop that one file into your server's `plugins/` directory, next to
   [MCLibs](https://github.com/MCEngine/plugin-libs) 0.5.0 or newer. MCAchievement does not load
   without it.

3. Start the server once. It writes `plugins/MCAchievement/config.yml` and stays off,
   because a fresh config ships `enable: false`:

   ```
   Plugin is set to 'enable: false' in config.yml. Shutting down MCAchievement...
   ```

   Set up `database` in that file (see [Accounts and storage](../information/accounts-and-storage.md)),
   set `enable: true`, and restart. A config without an `enable` key counts as off.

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

## Local development against a test server

Build with `./gradlew build` and copy
`platforms/engine/build/libs/MCAchievement-<version>.jar` into the test server's `plugins/`
directory, replacing the previous MCAchievement jar.

## If the plugin does not enable

| Symptom | Cause |
|---|---|
| `UnknownDependencyException: MCLibs` | MCLibs is not installed. |
| `Plugin is set to 'enable: false' in config.yml.` | The flag is off, as a fresh install ships it. Set up `database`, set `enable: true`, and restart. |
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

## What you can and cannot do with it yet

The achievements are the ones listed under `achievements:` in
`plugins/MCAchievement/config.yml`, and progress is saved to `mcachievement.db` beside it —
see [Accounts and storage](../information/accounts-and-storage.md). No gameplay event awards
anything yet: achievements are awarded by another plugin through the API, or by an AI agent
through the [MCAgents tools](../reference/ai-tools.md). [What is not built yet](../information/overview.md#what-is-not-built-yet).