---
name: mcachievement-award-achievement
description: Lets another plugin unlock an achievement of MCAchievement for a player or other account. Use it when an event in your plugin, such as a boss kill or a finished quest, earns an achievement.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2027-01-02"
---

# Award an Achievement of MCAchievement

MCAchievement counts some game events itself. For events of your own, your plugin decides when and calls it.

## When to Use

- Something in your plugin earns an achievement the server has.

Not for creating achievements. To take one back, call `CompletableFuture<Boolean> revoke(Account account, String achievementId)`. With MCRealm both work in the player's current realm, and an award answers empty while the realm is not known.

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
    compileOnly 'io.github.mcbelial:mcachievement-api:0.17.0'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.17.0'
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

/** Awards achievements. */
public final class AchievementAwarder {

    /** @return true only when this call unlocked it */
    public CompletableFuture<Boolean> award(UUID playerUuid, String achievementId) {
        MCAchievementProvider mcachievement = api();
        if (mcachievement == null) {
            return CompletableFuture.completedFuture(false);
        }
        return mcachievement.accountOf(playerUuid)
                .thenCompose(account -> mcachievement.award(account, achievementId))
                .thenApply(record -> record.isPresent());
    }

    /** The API of MCAchievement, or null on a server without it. Looked up at every call. */
    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. Call it where the achievement is earned. Congratulate only when it answers `true`:

```java
new AchievementAwarder().award(player.getUniqueId(), "monster_hunter")
        .whenComplete((unlockedNow, failure) -> { /* see Threads before you touch the player */ });
```

3. The function is `CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId)` of `io.github.mcbelial.mcachievement.common.MCAchievementProvider`. It answers the new `io.github.mcbelial.mcachievement.api.model.AchievementProgress(Account account, String achievementId, String scope, int count, Optional<Instant> unlockedAt)`, or empty when the id is unknown, the account already unlocked it or the realm is not known. An unlock also gives the rewards of the achievement. Calling it again is safe. No argument may be `null`.

4. An account is `io.github.mcengine.mclibs.api.account.Account(String type, UUID uuid)`. `Account.player(uuid)` is a player. A plugin of your own uses its own lower-case snake_case type of at most 50 characters, such as `new Account("clan", clanId)`. The same UUID under two types is two accounts. `CompletableFuture<Account> accountOf(UUID playerUuid)` answers the account of a player.

5. The next read shows the unlock at once. The future completes when it is stored. A failed future means the storage could not be read or written. When the write failed, the unlock stays in memory, and a second `award` writes it again and answers the record. `CompletableFuture<Void> unload(Account account)` writes it again too.

6. After you award an offline or own account, call `unload(account)` so it does not stay in memory. MCAchievement does that for players who quit.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future for an account that is in memory is usually already complete, so its callback runs on the thread that called. Otherwise it completes on the storage thread of MCAchievement. Before you touch a player or a world in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCAchievement

`award` answers `false`. The achievement is not remembered for later.

## Verification

1. Call `award` for a player with a defined id. It answers `true`.
2. Call it again. It answers `false`.
3. Call it with an unknown id. It answers `false`.
