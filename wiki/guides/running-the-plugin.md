# Running the plugin

## Install

1. Build it — see [Building](building.md). The artifact is:

   ```
   platforms/engine/build/libs/MCAchievement-<version>.jar
   ```

2. Drop that one file into your server's `plugins/` directory.

3. Start the server once. It writes `plugins/MCAchievement/config.yml` and stays off,
   because a fresh config ships `enable: false`:

   ```
   Plugin is set to 'enable: false' in config.yml. Shutting down MCAchievement...
   ```

   Set up `database` in that file (see [Accounts and storage](../information/accounts-and-storage.md)),
   set `enable: true`, and restart. A server upgrading from 0.3.0 or earlier has no `enable`
   key in its config and keeps running as before.

4. On success the log contains:

   ```
   Running on FOLIA; installing the folia scheduler.
   MCAchievement is enabled. Third-party plugins can request
   io.github.mcbelial.mcachievement.api.MCAchievementProvider from the services manager.
   ```

   On Paper the first line names `PAPER`, and on Spigot `SPIGOT`.

## One jar, every server

There is nothing to choose and no second download. The plugin detects the server at enable
time by probing for Folia's own `RegionizedServer` class, then for Paper's region
scheduler, and falls back to Spigot; it installs the matching
scheduler before anything else runs.

`folia-supported: true` is declared in `plugin.yml`. Without it Folia refuses to load the
plugin outright rather than letting detection run.

## Local development against a test server

Build with `./gradlew build` and copy
`platforms/engine/build/libs/MCAchievement-<version>.jar` into the test server's `plugins/`
directory, replacing the previous MCAchievement jar.

## If the plugin does not enable

| Symptom | Cause |
|---|---|
| `Plugin is set to 'enable: false' in config.yml.` | The flag is off, as a fresh install ships it. Set up `database`, set `enable: true`, and restart. |
| Server refuses to load it at all | `folia-supported` is missing, or the jar holds more than one `plugin.yml`. Check with `unzip -l … \| grep -c plugin.yml` — it must print `1`. |
| `Could not start the achievement service; disabling.` | The service failed to assemble. The stack trace above it is the real error; the plugin disables itself rather than running half-initialised. |
| `MCAchievement is not enabled; there is no provider` | You called `provider()` after `onDisable`, or before `onEnable` finished. Third-party plugins should ask the `ServicesManager` instead. |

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

At `0.2.0` the achievements are the ones listed under `achievements:` in
`plugins/MCAchievement/config.yml`, and progress is saved to `mcachievement.db` beside it —
see [Accounts and storage](../information/accounts-and-storage.md). No gameplay event awards
anything yet: achievements are awarded by another plugin through the API, or by an AI agent
through the [MCAgents tools](../reference/ai-tools.md). [What is not built yet](../information/overview.md#what-is-not-built-yet).