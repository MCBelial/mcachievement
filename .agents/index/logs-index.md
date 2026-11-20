---
name: logs-index
description: Index of wiki/logs/ — the release history of mcachievement, newest version first.
---

# Logs Index

**Scope:** `wiki/logs/`
**Parent:** [`root-index.md`](root-index.md)

This index owns `wiki/logs/`, the human release history. Any version directory added to or
removed from `wiki/logs/` is reflected here in the same commit, as is any document added to
or removed from a version directory.

A version directory is a **version claim**, so creating one requires explicit owner
approval — the same gate as changing `project-version` in `gradle.properties`. Never bump a
version to close a task.

A released version's log is never edited to change history: a correction goes in the next
version's log. Never re-tag, never delete a version directory.

Versions are listed newest first.

| Version | Directory | Summary | Documents |
|---|---|---|---|
| 0.5.0 | [`wiki/logs/0/5/0/`](../../wiki/logs/0/5/0/) | The shared `accounts` table and the MCMultiverse and MCRealm soft depends. | [`CHANGELOG.md`](../../wiki/logs/0/5/0/CHANGELOG.md) |
| 0.4.0 | [`wiki/logs/0/4/0/`](../../wiki/logs/0/4/0/) | Every player's progress keyed to the player account; MCIdentity no longer read. | [`CHANGELOG.md`](../../wiki/logs/0/4/0/CHANGELOG.md) |
| 0.3.1 | [`wiki/logs/0/3/1/`](../../wiki/logs/0/3/1/) | The `enable` flag, shipped `false` by default. | [`CHANGELOG.md`](../../wiki/logs/0/3/1/CHANGELOG.md) |
| 0.3.0 | [`wiki/logs/0/3/0/`](../../wiki/logs/0/3/0/) | A permission node for every AI tool. | [`CHANGELOG.md`](../../wiki/logs/0/3/0/CHANGELOG.md) |
| 0.2.0 | [`wiki/logs/0/2/0/`](../../wiki/logs/0/2/0/) | MCAgents layout, Minecraft 26.3, shared build and CI, MCAgents tools, MCIdentity accounts, SQLite. | [`CHANGELOG.md`](../../wiki/logs/0/2/0/CHANGELOG.md) |
| 0.1.0 | [`wiki/logs/0/1/0/`](../../wiki/logs/0/1/0/) | The initial scaffold and contracts — no content, no persistent storage. | [`CHANGELOG.md`](../../wiki/logs/0/1/0/CHANGELOG.md) |