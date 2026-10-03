---
name: agents-index
description: Index of .agents/rules/ — the instruction files that are specific to the mcachievement repository.
---

# Agents Index

**Scope:** `.agents/rules/`
**Parent:** [`root-index.md`](root-index.md)

This index owns `.agents/rules/`. Nothing outside that tree may dictate or write files
inside it. Any file added to or removed from `.agents/rules/` is reflected here in the
same commit.

These are **local** instructions only. Branching, commits, pull requests, the task
workflow, and the creators are served by the `lxagents-shared-instruction` connector and
are addressed as `agents://{folder}/{file}.md`; route into them through
`agents://index/root-index.md`. They are deliberately absent below — a local copy would
override the shared file by `name` and then silently go stale.

## Rules

| File | Purpose |
|---|---|
| [`../rules/repository.md`](../rules/repository.md) | Rules specific to this repository: the module layout, what must never be introduced, and the build commands. |
| [`../rules/gradle-multi-project.md`](../rules/gradle-multi-project.md) | Constraints on the six-module Gradle build — module scoping, the publishing gate, the silent no-`build.gradle` skip, and engine shading. |
| [`../rules/async-and-threading.md`](../rules/async-and-threading.md) | `CompletableFuture` everywhere, never blocking the game thread, and the Folia region-scheduler rules. |
