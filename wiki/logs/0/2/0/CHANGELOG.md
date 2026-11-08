# 0.2.0

**Released:** 2026-11-08

MCAchievement joins the rest of the plugin family: the MCAgents module layout, Minecraft
26.3, the shared MCEngine build plugin and CI, and the two optional integrations every
sibling has — MCAgents AI tools and MCIdentity accounts. Progress is now saved to SQLite.

## Breaking

- **Progress belongs to an `Account`, not a player UUID.** `AchievementProgress.playerId`
  is now `account`, every `MCAchievementProvider` method takes an `Account`, and
  `AchievementStore.loadProgress` / `saveProgress` take one too. Resolve a player with the
  new `MCAchievementProvider#accountOf(UUID)`.
- **Module coordinates.** `mcachievement-core` is gone; its classes are in
  `mcachievement-bukkit` under `io.github.mcbelial.mcachievement.bukkit`. `TranslatableText`
  is removed.

## Added

- **SpigotMC support.** `platforms:spigotmc` and `BukkitPlatformScheduler`; the universal
  jar detects Folia, then Paper, then falls back to Spigot.
- **`Account` and `AccountTypes`** in `mcachievement-api` — the `account_type` +
  `account_uuid` pair MCEconomy keys wallets by.
- **MCIdentity as a soft dependency**, bound by reflection: a player's progress belongs to
  their active identity when MCIdentity is installed, and to the player otherwise or when
  the identity cannot be read.
- **SQLite storage**, the new default (`database.type: sqlite`), keyed by
  `(account_type, account_uuid, achievement_id)`. `memory` remains for tests. A 0.1.0
  `player_id` table is migrated in place on first start, every row becoming a `player`
  account.
- **Achievements in `config.yml`**, under `achievements:`, with three examples.
- **MCAgents AI tools** in the new `mcachievement-tools` module: `achievement_list`,
  `achievement_get_my_progress`, and `achievement_award` (the server, or
  `mcbelial.mcachievement.agent.award`, default op). MCAgents is a soft dependency.
- **CI.** Publish and Release call MCEngine/actions; a version ships only when a
  `release/{version}` pull request merges.
- Wiki pages: [Accounts and storage](../../../information/accounts-and-storage.md),
  [AI tools](../../../reference/ai-tools.md), [Releasing](../../../guides/releasing.md).

## Changed

- The layout is `api`, `tools`, `common`, `bukkit`, `platforms:{spigotmc,papermc,foliamc,engine}`.
- Built against Minecraft 26.3 (`spigot-api`, `paper-api`, `folia-api`); `api-version` is
  `'1.20'`, as in the family.
- The root build applies `io.github.mcengine.build-logic` 0.1.0; the version catalogue and
  its Shadow pin are gone.
- A leaving player's progress is flushed and evicted from the cache.

## Fixed

- `unlocked_at` was written with `setTimestamp` and read with `getLong`; both now use epoch
  milliseconds.
- The registry kept definitions in no particular order; it now keeps configuration order.
