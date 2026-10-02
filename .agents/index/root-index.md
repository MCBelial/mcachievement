---
name: root-index
description: Root router — points to every other index in the mcachievement repository.
---

# Root Index

The single entry point to every index this repository can reach. This file lists indexes
and nothing else — never rules, never documentation, never direct links to leaf content.
Adding, removing, or renaming any index updates this table **in the same commit**.

Read exactly one branch per task, plus `memory-index.md`, which is read every session.

| Index | Scope | Load when |
|---|---|---|
| [`agents-index.md`](agents-index.md) | This repository's instruction set | You need a rule specific to this repository. |
| `{shared}/index/root-index.md` | The shared instruction set | You need a branching, commit, pull request, planning, or creator convention. |
| [`agent-wiki-index.md`](agent-wiki-index.md) | `.agents/wiki/` agent knowledge | You need an SOP, domain guideline, or operating context written for agents. |
| [`memory-index.md`](memory-index.md) | `.agents/memory/` dynamic state | You need prior task state or must record progress. |

`wiki/` — the human documentation tree — does not exist yet. When it is created it gets
its own `project-wiki-index.md`, and this table gains a row in the same commit.

## Shared overrides

| `name` | Local file | Replaces | Why |
|---|---|---|---|

No overrides — this repository uses the shared set unchanged. An empty override table is a
meaningful statement, not a placeholder.
