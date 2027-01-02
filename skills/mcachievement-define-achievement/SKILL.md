---
name: mcachievement-define-achievement
description: Lets another plugin create, change or delete achievements of MCAchievement. Use it when your plugin ships achievements of its own.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2027-01-02"
---

# Define an Achievement of MCAchievement

Definitions are kept in the storage of MCAchievement. Saving an id that exists replaces it, so save only when it is missing if the operator may edit it.

## When to Use

- Your plugin brings achievements.

Not for unlocking them.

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
    compileOnly 'io.github.mcbelial:mcachievement-api:0.17.0'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.17.0'
    compileOnly 'io.github.mcengine:mclibs-api:0.16.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCAchievement types, so your plugin also loads on a server without MCAchievement.

```java
package com.example.yourplugin;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.Trigger;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Brings one achievement. */
public final class AchievementDefiner {

    public CompletableFuture<Void> define() {
        MCAchievementProvider mcachievement = api();
        if (mcachievement == null || mcachievement.definition("zombie_slayer").isPresent()) {
            return CompletableFuture.completedFuture(null);
        }
        return mcachievement.save(new Achievement("zombie_slayer", AchievementCategory.COMBAT, "Zombie Slayer",
                "Kill 100 zombies.", "minecraft:iron_sword", 20, false,
                new Trigger(TriggerType.KILL, "zombie"), 100, List.of()));
    }

    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. `id` is 1 to 64 lower-case letters, digits and underscores. `new Reward(toolName, arguments)` in the list gives a reward through an AI tool of another plugin; `{player}` in an argument becomes the player's name. No permission is checked here, so never pass on what a player typed. `delete(id)` removes the achievement and everyone's progress with it.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. Go back to the right thread before you touch a player or a world in a callback. Never call `join()` on a game thread.

## Verification

1. Call `define`. `/mcachievement info zombie_slayer` shows it.
2. Call it again. Nothing changes.
