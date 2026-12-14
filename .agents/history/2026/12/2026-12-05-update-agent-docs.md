---
name: 2026-12-05 Update Agent Docs
description: Rebuilt AGENTS.md and .agents/ to follow the agent docs rules, moving the old rules, index, wiki and memory files into the new layout.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-05
related:
  - "[Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md)"
---

# 2026-12-05 Update Agent Docs

## Summary

The agent docs moved from the `index/`, `rules/`, `wiki/context/` and `memory/` folders to domain folders plus `skills/`, `state/`, `history/` and `decisions/`. No code, version or build file changed.

## Changes

- `AGENTS.md`: rewritten as the entry index with relative links.
- `.agents/architecture/`: `repository-map.md` moved from `wiki/context/`, `repository-rules.md` moved from `rules/repository.md`.
- `.agents/concurrency/async-and-threading.md`, `.agents/gradle/gradle-multi-project.md`: moved from `rules/`.
- `.agents/ci/release-workflows.md`: created from `.github/workflows/`.
- `.agents/skills/`: three skills brought to the skill template; `build-and-test.md`, `release-a-version.md` and `maintain-agent-docs.md` created.
- `.agents/state/`: `project-status.md`, `open-work.md`, `known-issues.md` created from `memory/state/repository-state.md`.
- `.agents/decisions/`: index and records 0001 to 0006 created.
- `.agents/history/`: six task records and `repository-state.md` moved from `memory/`, dated entries; index created.
- Removed: `.agents/index/` (seven files), replaced by `AGENTS.md`.

## Verification

- `./gradlew build`: not run.

## Agent Docs Updated

- [Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md): created.
- [[project-status]]: created.
