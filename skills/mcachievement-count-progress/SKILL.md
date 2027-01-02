---
name: mcachievement-count-progress
description: Lets another plugin count events towards achievements of MCAchievement, such as mobs or blocks of its own. Use it when something MCAchievement does not see itself should move a count.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2027-01-02"
---

# Count Towards Achievements of MCAchievement

MCAchievement counts vanilla kills, broken blocks, crafting, fishing and joins itself. Your plugin reports what it does not see.

## When to Use

- An action of your own plugin is the same as one of those triggers, such as a custom harvest that breaks `wheat`.

Not for a one-time unlock: award it instead. Do not report what MCAchievement already counts, or it counts twice.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs 0.16.0 or newer and MCAchievement on the server.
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
    compileOnly 'io.github.mcbelial:mcachievement-api:0.16.0'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.16.0'
    compileOnly 'io.github.mcengine:mclibs-api:0.16.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCAchievement types, so your plugin also loads on a server without MCAchievement.

```java
package com.example.yourplugin;

import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Counts towards achievements. */
public final class AchievementCounter {

    public CompletableFuture<Void> broke(UUID playerUuid, String block, int amount) {
        MCAchievementProvider mcachievement = api();
        return mcachievement == null ? CompletableFuture.completedFuture(null)
                : mcachievement.count(Account.player(playerUuid), TriggerType.BREAK, block, amount);
    }

    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. `target` is the id without `minecraft:`, such as `wheat` or `zombie`. `count(account, type, target, amount)` counts for every achievement with that trigger and that target or none. Counts stay in memory and are written every 30 seconds; an unlock is written at once and gives its rewards. `MANUAL` never counts.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. Go back to the right thread before you touch a player or a world in a callback. Never call `join()` on a game thread.

## Verification

1. Run `/mcachievement create farmer break:wheat 2 Farmer`, call `broke(uuid, "wheat", 2)`, and `/mcachievement progress` shows it unlocked.
