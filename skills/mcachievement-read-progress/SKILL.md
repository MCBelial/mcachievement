---
name: mcachievement-read-progress
description: Lets another plugin read which achievements of MCAchievement a player or other account unlocked, when, and its score. Use it for leaderboards, rank gates and profile menus.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2027-01-02"
---

# Read Achievement Progress of MCAchievement

Reads what an account unlocked. With MCRealm, every answer for a player is about the realm the player is in.

## When to Use

- Your plugin gates something on an achievement or a score.
- Your plugin shows a profile.

Not for unlocking an achievement.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs 0.20.0 or newer and MCAchievement on the server.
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
        url = 'https://maven.pkg.github.com/MCEngine/mclibs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcbelial:mcachievement-api:0.18.0'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.18.0'
    compileOnly 'io.github.mcengine:mclibs-api:0.20.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCAchievement types, so your plugin also loads on a server without MCAchievement.

```java
package com.example.yourplugin;

import io.github.mcbelial.mcachievement.common.MCAchievementProvider;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Reads progress. */
public final class AchievementProgressReader {

    /** @return whether the player unlocked it, false without MCAchievement */
    public CompletableFuture<Boolean> hasUnlocked(UUID playerUuid, String achievementId) {
        MCAchievementProvider mcachievement = api();
        if (mcachievement == null) {
            return CompletableFuture.completedFuture(false);
        }
        return mcachievement.accountOf(playerUuid)
                .thenCompose(mcachievement::unlockedOf)
                .thenApply(ids -> ids.contains(achievementId));
    }

    /** @return the total points of the player, 0 without MCAchievement */
    public CompletableFuture<Integer> score(UUID playerUuid) {
        MCAchievementProvider mcachievement = api();
        if (mcachievement == null) {
            return CompletableFuture.completedFuture(0);
        }
        return mcachievement.accountOf(playerUuid).thenCompose(mcachievement::scoreOf);
    }

    /** The API of MCAchievement, or null on a server without it. Looked up at every call. */
    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. Handle failure. A future fails when the storage cannot be read:

```java
new AchievementProgressReader().score(player.getUniqueId())
        .whenComplete((score, failure) -> { /* see Threads before you touch the player */ });
```

3. Use the functions of `io.github.mcbelial.mcachievement.common.MCAchievementProvider`:

| Function | The future holds |
|---|---|
| `CompletableFuture<Account> accountOf(UUID playerUuid)` | The account of a player |
| `CompletableFuture<List<AchievementProgress>> progressOf(Account account)` | Every progress record |
| `CompletableFuture<Optional<AchievementProgress>> progressOf(Account account, String achievementId)` | The record of one achievement, empty when there is none |
| `CompletableFuture<Set<String>> unlockedOf(Account account)` | The unlocked ids |
| `CompletableFuture<Integer> scoreOf(Account account)` | The points of the unlocked achievements that are still defined |

No argument may be `null`.

4. An account is `io.github.mcengine.mclibs.api.account.Account(String type, UUID uuid)`. `Account.player(uuid)` is a player. A plugin of your own uses its own lower-case snake_case type of at most 50 characters, such as `new Account("clan", clanId)`. The same UUID under two types is two accounts.

5. `io.github.mcbelial.mcachievement.api.model.AchievementProgress(Account account, String achievementId, String scope, int count, Optional<Instant> unlockedAt)`. `scope` is the realm id, empty without MCRealm. `count` is how far the count is. `isUnlocked()` is `true` when `unlockedAt` is present.

6. A read keeps the account in memory. MCAchievement drops players when they join and when they quit. After you read many offline or own accounts, call `CompletableFuture<Void> unload(Account account)` for each.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future for an account that is in memory is usually already complete, so its callback runs on the thread that called. Otherwise it completes on the storage thread of MCAchievement. Before you touch a player or a world in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCAchievement

`hasUnlocked` answers `false` and `score` answers `0`.

## Verification

1. For a new player `score` answers `0`.
2. Award the player an achievement. `hasUnlocked` answers `true` and `score` its points.
3. Restart the server. The answers stay, unless `database.type` is `memory`.
