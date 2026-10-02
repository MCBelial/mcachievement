---
name: agent-wiki-index
description: Index of .agents/wiki/ — the knowledge written for agents, distinct from the human wiki.
---

# Agent Wiki Index

**Scope:** `.agents/wiki/`
**Parent:** [`root-index.md`](root-index.md)

This index owns `.agents/wiki/`. Nothing outside that tree may dictate or write files
inside it. Any file added to or removed from `.agents/wiki/` is reflected here in the same
commit.

Agent knowledge. Distinct from the human `wiki/`, which does not exist yet and will be
indexed by its own `project-wiki-index.md`. The two trees never duplicate each other: a
fact lives in `wiki/`, and the agent page links to it rather than restating it.

| File | Purpose |
|---|---|
| [`context/repository-map.md`](context/repository-map.md) | Orientation before any work: layout, build and test commands, entry points, generated paths, and build traps. |
