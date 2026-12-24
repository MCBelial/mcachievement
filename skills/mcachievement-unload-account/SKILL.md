---
name: mcachievement-unload-account
description: Lets another plugin drop the MCAchievement progress of an account from memory, writing first what is not stored yet. Use it when an account of your own, such as a disbanded clan, goes away or after awarding offline players.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2026-12-24"
---

# Unload an Account of MCAchievement

MCAchievement keeps every account it has read in memory. It drops players when they quit. Other accounts stay until your plugin unloads them.

## When to Use

- Your plugin reads or awards accounts of its own, or offline players.
- A failed award must be written again.

Not needed for online players. It does not delete stored progress.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs and MCAchievement on the server. MCAchievement is off until `enable: true` is set in `plugins/MCAchievement/config.yml`.
- `plugin.yml` of your plugin:

```yaml
softdepend: [MCLibs, MCAchievement]
```

  Use `depend: [MCAchievement]` when your plugin is useless without it.

- `build.gradle` of your plugin. `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a GitHub account and a token with `read:packages`.

```groovy
repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCBelial/mcachievement'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/plugin-libs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcbelial:mcachievement-api:0.9.1'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.9.1'
    compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCAchievement types, so your plugin also loads on a server without MCAchievement.

```java
package com.example.yourplugin;

import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Frees accounts of clans. */
public final class ClanAchievements {

    /** @return a future that completes once the progress is stored and out of memory */
    public CompletableFuture<Void> unload(UUID clanId) {
        MCAchievementProvider mcachievement = api();
        return mcachievement == null ? CompletableFuture.completedFuture(null)
                : mcachievement.unload(new Account("clan", clanId));
    }

    /** The API of MCAchievement, or null on a server without it. Looked up at every call. */
    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. Call it when you are done with the account, and log a failure:

```java
new ClanAchievements().unload(clanId)
        .whenComplete((done, failure) -> { /* on failure the account stays in memory: try again */ });
```

3. The function is `CompletableFuture<Void> unload(Account account)` of `io.github.mcbelial.mcachievement.common.MCAchievementProvider`. It writes the progress only when the storage does not have it yet, for example after a failed award. It does not accept `null`.

4. An account is `io.github.mcengine.mclibs.api.account.Account(String type, UUID uuid)`. `Account.player(uuid)` is a player. A plugin of your own uses its own lower-case snake_case type of at most 50 characters, such as `new Account("clan", clanId)`. The same UUID under two types is two accounts.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future for an account that is in memory is usually already complete, so its callback runs on the thread that called. Otherwise it completes on the storage thread of MCAchievement. Before you touch a player or a world in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCAchievement

The future completes at once. There is nothing to unload.

## Verification

1. Award a clan account, then call `unload`. The future completes without an error.
2. Read the clan again. The unlock is still there.
