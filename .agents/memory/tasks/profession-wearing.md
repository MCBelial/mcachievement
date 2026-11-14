---
name: profession-wearing
description: Task record for MCAchievement 0.4.0, every player's progress keyed to the player account now that MCIdentity is one character per player wearing a profession.
---

# Profession wearing

**Status:** in progress

## Goal

MCIdentity 5.0.0 replaced identities with profession wearing: one character per player
UUID, wearing one profession at a time, and it no longer exposes `getActiveIdentity`.
Achievement progress is no longer split per identity, so MCAchievement keys every player's
progress to the player account and stops reading MCIdentity.

## Objective

* Every player resolves to `account_type = player`, `account_uuid` = the player UUID; the
  `(account_type, account_uuid, achievement_id)` key stays in every table and API contract.
* `IdentitySource`, `MCIdentityBridge`, `PlayerAccounts.identities` and
  `AccountTypes.IDENTITY` are removed; `AccountBinding` always binds `PlayerAccounts.players()`.
* `achievement_get_my_progress` no longer words its answer for an identity.
* Every platform `plugin.yml` declares `softdepend: [MCAgents]`.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Per-profession achievements | No. Progress belongs to the player; a profession condition can be added to achievement definitions later. |
| Legacy identity rows | None kept. Nothing is in production, so no migration or fallback. |
| Version | `0.4.0`: the `api` loses `AccountTypes.IDENTITY` (pre 1.0, so a minor bump). |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/profession-wearing` | |
| 2 | Key progress to the player | `refactor/profession-wearing` | |
| 3 | Release | `release/0.4.0` | |

## Progress

### Task 1 — plan/profession-wearing

* Added this record and its memory index row.
* Next: task 2 removes the MCIdentity binding.

### Task 2 — refactor/profession-wearing

* `AccountBinding.bind` always returns `PlayerAccounts.players()`.
* Deleted `common/account/IdentitySource` and `bukkit/host/MCIdentityBridge`; removed
  `PlayerAccounts.identities` and `AccountTypes.IDENTITY`.
* `achievement_get_my_progress` answers "You unlocked:" or "You have not unlocked any
  achievements yet." only.
* Every platform `plugin.yml` declares `softdepend: [MCAgents]`; the `config.yml` comment
  names the player account.
* Local run: common 7, tools 7 tests pass.
* Docs: README, `wiki/information/{overview,accounts-and-storage}.md`,
  `wiki/reference/{api-surface,ai-tools}.md`, project wiki index, repository state.
* Next: task 3 cuts 0.4.0.
