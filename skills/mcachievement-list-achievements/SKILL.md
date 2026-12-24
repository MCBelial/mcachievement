---
name: mcachievement-list-achievements
description: Lets another plugin list the achievements of MCAchievement and look one up, with its name, category and points. Use it to show a menu or to check that an achievement id exists.
metadata:
  tags: agents/skill plugin/mcachievement
  updated: "2026-12-24"
---

# List the Achievements of MCAchievement

The server owner defines achievements in `config.yml` of MCAchievement. This skill reads them.

## When to Use

- Your plugin shows the achievements in a menu or a command.
- Your plugin checks an id from its own configuration.

Not for reading what a player unlocked. You cannot add achievements from code.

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
    compileOnly 'io.github.mcbelial:mcachievement-api:0.9.0'
    compileOnly 'io.github.mcbelial:mcachievement-common:0.9.0'
    compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCAchievement types, so your plugin also loads on a server without MCAchievement.

```java
package com.example.yourplugin;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;

import java.util.List;
import java.util.Optional;

import org.bukkit.Bukkit;

/** Reads the achievement definitions. */
public final class AchievementList {

    /** @return the names of the achievements that are not secret */
    public List<String> visibleNames() {
        MCAchievementProvider mcachievement = api();
        return mcachievement == null ? List.of() : mcachievement.definitions().stream()
                .filter(achievement -> !achievement.hidden())
                .map(Achievement::nameKey)
                .toList();
    }

    /** @return whether the server defines this id */
    public boolean exists(String achievementId) {
        MCAchievementProvider mcachievement = api();
        Optional<Achievement> found = mcachievement == null
                ? Optional.empty() : mcachievement.definition(achievementId);
        return found.isPresent();
    }

    /** @return how many combat achievements there are */
    public int combatCount() {
        MCAchievementProvider mcachievement = api();
        return mcachievement == null ? 0 : mcachievement.definitionsIn(AchievementCategory.COMBAT).size();
    }

    /** The API of MCAchievement, or null on a server without it. Looked up at every call. */
    private static MCAchievementProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCAchievement")
                ? Bukkit.getServicesManager().load(MCAchievementProvider.class) : null;
    }
}
```

2. Use the functions of `io.github.mcbelial.mcachievement.common.MCAchievementProvider`. All read memory and answer at once:

| Function | Answers |
|---|---|
| `List<Achievement> definitions()` | Every achievement, in configuration order |
| `Optional<Achievement> definition(String achievementId)` | The achievement with this id. Do not pass `null` |
| `List<Achievement> definitionsIn(AchievementCategory category)` | The achievements of one category |

3. `io.github.mcbelial.mcachievement.api.model.Achievement(String id, AchievementCategory category, String nameKey, String descriptionKey, String iconKey, int points, boolean hidden)`. `nameKey`, `descriptionKey` and `iconKey` hold the `name`, `description` and `icon` text of `config.yml`. Do not show a `hidden` achievement to a player who has not unlocked it.

4. `io.github.mcbelial.mcachievement.api.model.AchievementCategory` is `PROGRESSION`, `EXPLORATION`, `COMBAT`, `GATHERING` or `SPECIAL`. `getCode()` is the lower-case name, and `fromCode(code)` answers `null` for an unknown code.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future for an account that is in memory is usually already complete, so its callback runs on the thread that called. Otherwise it completes on the storage thread of MCAchievement. Before you touch a player or a world in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCAchievement

The list is empty, `exists` answers `false` and the count is `0`.

## Verification

1. With the default `config.yml`, `exists("explorer")` answers `true` and `visibleNames` holds `Explorer`.
2. Remove MCAchievement. Your plugin starts with no error and the list is empty.
