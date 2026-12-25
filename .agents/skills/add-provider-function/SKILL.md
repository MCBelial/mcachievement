---
name: add-provider-function
description: Add one public function to MCAchievementProvider, the API file of MCAchievement, with its test and its user skill. Use when another plugin, a listener or a tool needs something the provider does not offer.
metadata:
  tags: agents/skill area/api
  related: "repository-rules"
  updated: "2026-12-25"
---

# Add a Provider Function

Outcome: one new function in `MCAchievementProvider` that other plugins and this plugin can call.

## When to Use

- Another plugin needs data or an action of MCAchievement.
- A listener or a tool would otherwise reach the cache or the store for something other plugins need too.

Not for something only one internal class uses.

## Steps

Main sources are under `common/src/main/java/io/github/mcbelial/mcachievement/common/`.

1. **Put the work in its class.** The provider only calls it.

   | The function | The work goes in |
   |---|---|
   | reads definitions | `registry/CachedAchievementRegistry` |
   | loads, saves or drops progress | `cache/AchievementCache` |
   | derives from unlocked achievements | `UnlockedAchievements` |
   | awards | `AchievementAwards` |
   | needs a new storage operation | `AchievementStore` in `api/.../storage/`, implemented in `storage/SqlAchievementStore` and `storage/InMemoryAchievementStore` |
   | needs a player or a world | a small interface in `common`, implemented in `bukkit` |

2. **Add the function** to `MCAchievementProvider.java`. It guards at most once, makes one call and returns. No loop, stream, cache, lock, log, SQL or scheduling. Example:

   ```java
   /**
    * @param account the account
    * @return a future with the sum of the points of its unlocked achievements
    */
   public CompletableFuture<Integer> scoreOf(final Account account) {
       return this.unlocked.scoreOf(account);
   }
   ```

3. **Document it there only.** The Javadoc says what it does, each parameter, what the future holds and when it fails. The class comment already covers threads and `null`. The class that does the work checks for `null`.
4. **Use it.** `MCAchievementLifecycle` passes the provider to `listener/PlayerAccountListener` and `bridge/BukkitAchievementToolPort` by constructor.
5. **Test** the class that does the work, under `common/src/test/java/`. `ArchitectureBoundaryTest` reads the source of the provider and fails on loops, streams, locks and static instances.
6. **Update the user skill** in the same commit. `skills/mcachievement-*/SKILL.md` hold one job each for developers of other plugins (list, read progress, award, unload). Add the exact signature to the skill of that job, or add `skills/mcachievement-{verb}-{noun}/SKILL.md` in the same shape. The website publishes these files, so write only what a caller needs, and compile each Java example.
7. **Update the docs**: `wiki/reference/api-surface.md`. A changed or removed function breaks other plugins: say so in the history entry.

## Verification

- `./gradlew build` passes. `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) must be in the environment, because the MCLibs libraries come from GitHub Packages.
- The function and its signature appear in a file under `skills/`.
