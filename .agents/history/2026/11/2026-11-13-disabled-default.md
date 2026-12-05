---
name: 2026-11-13 Disabled Default
description: Task record for giving MCAchievement an enable flag that ships false, so a server owner configures storage before it first runs, through release 0.3.1.
tags:
  - agents/history
  - area/bukkit
date: 2026-11-13
---

# 2026-11-13 Disabled Default

**Status:** done

*Opened on project version 0.3.0; closed on 0.3.1.*

## Goal

A fresh install opens no database until the server owner has set up `config.yml`,
including `database.type`, so MCAchievement never starts against a store nobody chose.
Every MCPlugins plugin follows the same rule; this one had no `enable` key at all.

## Objective

* Every platform `config.yml` (engine, spigotmc, papermc, foliamc) starts with
  `enable: false`.
* While `enable` is `false` the plugin logs one warning and disables itself before it reads
  achievements or opens storage, with no error, no service, no listener and no tools.
* A server upgrading from 0.3.0 or earlier has a `config.yml` with no `enable` key; it keeps
  running, because a missing key is read as `true`.
* The wiki shows the flag.
* `./gradlew build` passes; Publish and Release are green on 0.3.1.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Missing `enable` key | Read as `true`: every installed server's config predates the key, and an upgrade must not switch them off. New installs get `false` from the shipped file. |
| Version | `0.3.1`: a new installs-only default, nothing breaks for an installed server. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/disabled-default` | #20 |
| 2 | Ship the plugin disabled | `fix/disabled-default` | #21 |
| 3 | Release 0.3.1 | `release/0.3.1` | #22 |

## Progress

### Task 1 — plan/disabled-default

Record opened. Nothing built yet.

### Task 2 — fix/disabled-default

* All four platform `config.yml` start with `enable: false` and a comment to set up
  `database` first.
* `AbstractMCAchievementPlugin#onEnable` checks the flag right after `saveDefaultConfig`,
  before the registry, storage, service, listener or tools; a missing key reads as `true`.
  `onDisable` already tolerates a provider and store that were never built.
* `wiki/guides/running-the-plugin.md` and `wiki/information/accounts-and-storage.md`
  describe the flag.

### Task 3 — release/0.3.1

`project-version` 0.3.1, `wiki/logs/0/3/1/CHANGELOG.md`, record closed.
