---
name: project-wiki-index
description: Index of wiki/ — the human documentation tree, for contributors, server owners, and plugin authors.
---

# Project Wiki Index

**Scope:** `wiki/`
**Parent:** [`root-index.md`](root-index.md)

This index owns `wiki/`, the human documentation tree. No file outside that tree may
dictate or write files inside it. Any file added to or removed from `wiki/` is reflected
here in the same commit.

These pages are written for humans: contributors, server owners, and plugin authors. The
facts live **here**. The agent-facing pages under `.agents/wiki/` carry only the procedure
and framing that exists so an agent behaves correctly, and link back to these — they do not
restate them. A fact that appears on both sides is a fact that will go stale on one side.

## Information

| File | Purpose |
|---|---|
| [`wiki/information/overview.md`](../../wiki/information/overview.md) | What the project is, who it is for, and what is not built yet. |
| [`wiki/information/architecture.md`](../../wiki/information/architecture.md) | The modules, the dependency direction, scheduling, and the storage boundary. |
| [`wiki/information/accounts-and-storage.md`](../../wiki/information/accounts-and-storage.md) | Who progress belongs to (the player account), the shared `accounts` table, the SQLite progress table, and config-defined achievements. |

## Guides

| File | Purpose |
|---|---|
| [`wiki/guides/building.md`](../../wiki/guides/building.md) | Build and test commands, the shaded jar, and two silent build failures. |
| [`wiki/guides/running-the-plugin.md`](../../wiki/guides/running-the-plugin.md) | Installing one jar on SpigotMC, PaperMC or Folia, and what to do when it does not enable. |
| [`wiki/guides/releasing.md`](../../wiki/guides/releasing.md) | How Publish and Release cut a version from a `release/{version}` pull request, and how to retry. |

## Reference

| File | Purpose |
|---|---|
| [`wiki/reference/api-surface.md`](../../wiki/reference/api-surface.md) | The public API third-party plugins call, and the model records. |
| [`wiki/reference/ai-tools.md`](../../wiki/reference/ai-tools.md) | The MCAgents tools MCAchievement registers, who may call each, and the reload limit. |

## Logs

Release notes, one directory per version. Routed from
[`logs-index.md`](logs-index.md).

| File | Purpose |
|---|---|
| [`wiki/logs/0/2/0/CHANGELOG.md`](../../wiki/logs/0/2/0/CHANGELOG.md) | 0.2.0 — MCAgents layout, shared build and CI, AI tools, MCIdentity accounts, SQLite. |
| [`wiki/logs/0/1/0/CHANGELOG.md`](../../wiki/logs/0/1/0/CHANGELOG.md) | 0.1.0 — the initial scaffold and contracts. |