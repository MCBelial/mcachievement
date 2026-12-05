---
name: 2026-11-08 Modernize Plugin
description: Task record for bringing mcachievement up to the MCAgents layout, the shared Gradle plugin and CI, MCAgents tools, and MCIdentity accounts.
tags:
  - agents/history
  - area/gradle
date: 2026-11-08
---

# 2026-11-08 Modernize Plugin

**Goal.** Bring mcachievement in line with the rest of the plugin family so it builds,
ships, and integrates the same way they do.

**Objective.** On `master`, after the release PR merges:

* the module layout matches MCAgents — `api`, `tools`, `common`, `bukkit`,
  `platforms:{spigotmc,papermc,foliamc,engine}` — on Java 25 and Minecraft 26.3;
* the root build applies `io.github.mcengine.build-logic` 0.1.0 from MCEngine/gradle-plugin;
* `.github/workflows/publish.yml` and `release.yml` call MCEngine/actions, and the
  Publish and Release runs for the release pass;
* MCAgents is a soft dependency and, when present, gets MCAchievement's AI tools from a
  `tools` module bound by reflection;
* MCIdentity is a soft dependency: progress belongs to an account
  (`account_type`, `account_uuid`) the way MCEconomy keys wallets — the active identity
  when MCIdentity is bound, the player otherwise.

**Detail.** The request came from the project owner with the instruction to pick the
recommended option whenever a choice comes up, so the choices below are recorded rather
than asked.

## Tasks

| # | Title | Scope (one line) | Repository | Branch | Files / areas | PR |
|---|---|---|---|---|---|---|
| 1 | Task record | Write this record before the work | mcachievement | `plan/modernize-plugin` | this file, `.agents/index/memory-index.md` | #10 |
| 2 | Project structure | MCAgents layout, Minecraft 26.3, SpigotMC module, the shared Gradle plugin | mcachievement | `build/project-structure` | `settings.gradle`, `build.gradle`, every module `build.gradle`, `bukkit/**`, `platforms/**`, docs | #11 |
| 3 | CI workflows | Publish and Release callers of MCEngine/actions | mcachievement | `ci/github-workflows` | `.github/workflows/*.yml`, docs | #12 |
| 4 | Account storage | Account keys, MCIdentity soft dependency, SQLite with `account_type`/`account_uuid` and an in-place migration, config-defined achievements | mcachievement | `feat/account-storage` | `api/**`, `common/**`, `bukkit/**`, `platforms/*/src/main/resources/**`, docs | #13 |
| 5 | MCAgents tools | Soft dependency and a reflective `tools` module | mcachievement | `feat/mcagents-tools` | `tools/**`, `bukkit/**`, `settings.gradle`, `build.gradle`, plugin.yml, docs | #14 |
| 6 | Release | Version bump, changelog, close this record | mcachievement | `release/0.2.0` | `gradle.properties`, `wiki/logs/0/2/0/`, indexes, this record | |

Task 4 comes before task 5 although the owner listed the tools second: the tools read a
player's progress, and progress is keyed by account only after task 4. Writing them
against player UUIDs first would mean rewriting them one branch later.

## Decisions

* **Layout is MCStory's flavour of the MCAgents layout.** `bukkit` replaces
  `platforms:bukkit:core`, the platforms move up to `platforms/*`, a `spigotmc` module is
  added, and the plugin lifecycle moves into an abstract plugin in `bukkit` so the three
  platform plugins and the engine differ only in the scheduler they install. This reverses
  the 0.1.0 "PaperMC and Folia only" decision, because the owner asked for the MCAgents
  layout, which ships SpigotMC too.
* **`bukkit` compiles against `spigot-api` 26.3**, as in every sibling, so it can no longer
  use Adventure. `TranslatableText` is removed; it had no callers. The 0.1.0 rule that
  every platform string is a `Component.translatable()` is retired with it.
* **The version catalogue is dropped.** The siblings pin coordinates inline, and the shared
  plugin supplies Shadow, so `libs.plugins.shadow` (which pinned 9.4.1) has to go anyway.
* **Storage is SQLite by default, memory for tests and throwaway servers.** The 0.1.0
  `SqlAchievementStore` existed but was never wired. It is rekeyed to
  `(account_type, account_uuid, achievement_id)` and opened through the facade; the driver
  comes from the plugin.yml `libraries` section, as in MCEconomy. A table left with the
  0.1.0 `player_id` column is migrated in place, every row becoming `account_type =
  'player'`.
* **Definitions come from `config.yml`.** The registry was empty in 0.1.0, which would leave
  every tool answering "no achievements". A server owner lists them under `achievements:`.
* **MCIdentity fallback is the player account**, as in MCStory: an achievement list holds
  nothing worth going inert for, unlike a wallet.
* **Tools:** `achievement_list` (anyone), `achievement_get_my_progress` (online player,
  own account only), `achievement_award` (the server, or a player holding
  `mcbelial.mcachievement.agent.award`, default op).
* **Version `0.2.0`.** The API changes shape (player UUID → account), which is a minor bump
  in `0.x`. Chosen under the owner's standing "pick the recommended option" instruction.

## Task log

### Task 1 — `plan/modernize-plugin`

Opened this record and its memory-index row. Nothing else.

### Task 2 — `build/project-structure`

Moved onto the MCAgents layout. `platforms:bukkit:core` is now `bukkit` (package
`…mcachievement.bukkit`), the platforms sit directly under `platforms/`, and
`platforms:spigotmc` is new with a `BukkitPlatformScheduler` in `bukkit`. The lifecycle the
engine used to own is `AbstractMCAchievementPlugin`; the three platform plugins and the
engine only pick a scheduler, and the engine detects Folia, then Paper (by its region
scheduler interface), then falls back to Spigot.

Minecraft 26.3 everywhere: `spigot-api 26.3-R0.1-SNAPSHOT`, `paper-api 26.3.build.+`,
`folia-api 26.3.build.5-alpha` — the coordinates MCAgents and MCStory use. `api-version`
is `'1.20'`, as in the family. The root build is the convention plugin alone, so the
`subprojects` block, the version catalogue and its Shadow 9.4.1 pin are gone.

Verified: `./gradlew build` green with JDK 25, the engine jar holds one `plugin.yml` and all
three schedulers. The convention plugin was resolved from `mavenLocal` here, because the
session's token cannot read GitHub Packages; CI reads it with `GITHUB_TOKEN`.

The local rule files `repository.md`, `gradle-multi-project.md` and `async-and-threading.md`
were updated in place: they described the layout the owner asked to replace, so leaving
them would make them wrong rather than merely incomplete.

### Task 3 — `ci/github-workflows`

Added `publish.yml` and `release.yml`, copied from MCStory with only the jar name changed:
both call `MCEngine/actions/.github/workflows/{publish,release}.yml@master`, Publish runs only
when a `release/{version}` pull request merges into `master`, and Release follows a
successful Publish. `wiki/guides/releasing.md` explains the flow for humans, and the
"no CI" lines are gone from the overview and the state file. The first real run is the
release task's merge.

### Task 4 — `feat/account-storage`

Progress is keyed by `Account(type, uuid)` in `api` (copied from MCStory with its
`AccountTypes`): `AchievementProgress.account`, `AchievementStore.loadProgress/saveProgress`,
and every `MCAchievementProvider` method take an `Account`, and the provider gains
`accountOf(UUID)`. `AchievementStore.open()` is new — the place a backend prepares itself.

MCIdentity is a soft dependency: `bukkit/host/MCIdentityBridge` + `AccountBinding` (from
MCStory) bind its active-identity lookup by reflection, and `common/account/PlayerAccounts`
turns a player into `identity` + identity UUID, falling back to `player` + player UUID.

Storage: `SqlAchievementStore` is rekeyed to `(account_type, account_uuid,
achievement_id)` with the column widths MCEconomy uses, runs on its own single thread, and
saves each account in one transaction. `ProgressSchema.prepare` migrates a 0.1.0
`player_id` table in place (rename aside, create, copy as `player`, drop). The facade now
offers `SQLITE` (default, driver from plugin.yml `libraries`, registered through the
plugin's own class loader) and `MEMORY`. Fixed on the way: 0.1.0 wrote `unlocked_at` with
`setTimestamp` but read it with `getLong`; both sides now use epoch milliseconds.

Definitions come from `achievements:` in `config.yml` (`bukkit/config/AchievementsConfig`),
storage from `database:` (`StorageConfig`), and `PlayerQuitListener` flushes and evicts a
leaving player's account. Tests: `SqlAchievementStoreTest` (round trip, account
separation, the 0.1.0 migration) and `PlayerAccountsTest`; `./gradlew build` green.

### Task 5 — `feat/mcagents-tools`

New `tools` module, the family convention (MCEconomy's `PluginTool`, `MCAgentsToolAdapter`
and `ToolCaller`, with `ToolCaller.isServer()` added): `achievement_list`,
`achievement_get_my_progress` and `achievement_award`, behind `AchievementToolPort`.
`bukkit/bridge/MCAgentsToolRegistrar` registers them and the `achievement` category with
MCAgents by reflection at enable; `BukkitAchievementToolPort` implements the port over
`AchievementService`. Wiring follows the convention: `bukkit` `compileOnly` /
`testImplementation`, `engine` `implementation`, `tools` added to `publishedModules`.

plugin.yml gains `MCAgents` in `softdepend` and `mcbelial.mcachievement.agent.award`
(default op) under `mcbelial.mcachievement.*`. `CachedAchievementRegistry` now keeps the
configuration order (it used `Map.copyOf`, which does not). The architecture page's claim
that the platform jars run on their own was wrong — they bundle nothing — and is corrected
here. `AchievementToolsTest` covers the proxy, the hidden-achievement rule, the caller
checks and both award targets; `./gradlew build` green, ten tool classes in the engine jar.

### Task 6 — `release/0.2.0`

`project-version` 0.2.0, `wiki/logs/0/2/0/CHANGELOG.md` with its rows in `logs-index.md`
and `project-wiki-index.md`, the status lines in the README, overview and running guide,
and the state file rewritten. Pull requests #10–#14 merged in order by rebase, each restacked onto `master` first; Publish and Release run on the release merge.
