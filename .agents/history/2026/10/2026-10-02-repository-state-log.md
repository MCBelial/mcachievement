---
name: 2026-10-02 Repository State
description: Live state of MCAchievement, covering what is built, what is not built yet, and the next obvious step.
tags:
  - agents/history
  - area/repository
date: 2026-10-02
---

# 2026-10-02 Repository State

Accurate as of release 0.5.0 ([`../tasks/shared-accounts.md`](../tasks/shared-accounts.md)).
The task records are what is current in between. Modules, build and publishing are in
[`../../wiki/context/repository-map.md`](../../wiki/context/repository-map.md) and the rules
under `.agents/rules/`.

## Built

| Area | State |
|---|---|
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded engine jar. |
| Storage | SQLite (default), or memory for tests, keyed by `(account_type, account_uuid, achievement_id)`. |
| Accounts | Player accounts only, registered in the shared `accounts` table; MCIdentity is not read since 0.4.0. |
| AI | MCAgents soft dependency, three tools in category `achievement`. |
| Config | `enable` ships `false`; achievements are defined under `achievements` in `config.yml`. |

## Not built yet

* **Gameplay awards.** No listener awards an achievement on its own.
* **Commands.** None.
* **MySQL, PostgreSQL, central-server storage.**
* **A `LICENSE`.** Never invented. The owner has not supplied a type, holder, or year.

## Next obvious step

Gameplay triggers for the config-defined achievements, and a `/achievements` command.
