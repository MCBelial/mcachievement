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

Agent knowledge, distinct from the human `wiki/` indexed by
[`project-wiki-index.md`](project-wiki-index.md). The two trees never duplicate each other:
a fact lives in `wiki/`, and the agent page links to it rather than restating it.

| File | Purpose |
|---|---|
| [`../wiki/context/repository-map.md`](../wiki/context/repository-map.md) | Where to start reading, the generated paths to leave alone, and the failures that are silent. |
