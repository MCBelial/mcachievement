---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## No LICENSE file ^no-license

- **Where:** repository root
- **Symptom:** There is no `LICENSE`. The owner has not supplied a type, holder or year, and none may be invented.
- **Workaround:** None.
- **Evidence:** [[2026-10-02-repository-state-log]]

## Tests only in common and tools ^limited-test-coverage

- **Where:** `api/`, `bukkit/`, `platforms/engine/`
- **Symptom:** A change there is verified by compilation and `ArchitectureBoundaryTest`.
- **Workaround:** See [Build and Test mcachievement](../skills/build-and-test/SKILL.md).
- **Evidence:** [[repository-rules#Verifying a change]]
