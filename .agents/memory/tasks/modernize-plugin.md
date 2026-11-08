---
name: memory-tasks-modernize-plugin
description: Task record for bringing mcachievement up to the MCAgents layout, the shared Gradle plugin and CI, MCAgents tools, and MCIdentity accounts.
---

# Task record — modernize the plugin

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
| 1 | Task record | Write this record before the work | mcachievement | `plan/modernize-plugin` | this file, `.agents/index/memory-index.md` | |
| 2 | Project structure | MCAgents layout, Minecraft 26.3, SpigotMC module, the shared Gradle plugin | mcachievement | `build/project-structure` | `settings.gradle`, `build.gradle`, every module `build.gradle`, `bukkit/**`, `platforms/**`, docs | |
| 3 | CI workflows | Publish and Release callers of MCEngine/actions | mcachievement | `ci/github-workflows` | `.github/workflows/*.yml`, docs | |
| 4 | Account storage | Account keys, MCIdentity soft dependency, SQLite with `account_type`/`account_uuid` and an in-place migration, config-defined achievements | mcachievement | `feat/account-storage` | `api/**`, `common/**`, `bukkit/**`, `platforms/*/src/main/resources/**`, docs | |
| 5 | MCAgents tools | Soft dependency and a reflective `tools` module | mcachievement | `feat/mcagents-tools` | `tools/**`, `bukkit/**`, `settings.gradle`, `build.gradle`, plugin.yml, docs | |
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
