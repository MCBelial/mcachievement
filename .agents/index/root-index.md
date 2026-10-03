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
| [`project-wiki-index.md`](project-wiki-index.md) | `wiki/` human documentation | You need a page written for a human reader — a contributor, server owner, or plugin author. |
| [`logs-index.md`](logs-index.md) | `wiki/logs/` release history | You need to know what changed in a version, or whether a version directory may be created. |
| [`memory-index.md`](memory-index.md) | `.agents/memory/` dynamic state | You need prior task state or must record progress. |

## Shared overrides

| `name` | Local file | Replaces | Why |
|---|---|---|---|

No overrides — this repository uses the shared set unchanged. An empty override table is a
meaningful statement, not a placeholder.
