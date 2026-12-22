---
name: 0006 Compile the Engine Against the Folia API Only
description: platforms/engine compiles against folia-api alone because the three server APIs share one Gradle capability.
tags:
  - agents/decision
date: 2026-11-08
status: superseded
related:
  - "[[gradle-multi-project]]"
  - "[[0007-shared-code-from-mclibs]]"
---

# 0006 Compile the Engine Against the Folia API Only

## Context

`spigot-api`, `paper-api` and `folia-api` declare the same `org.spigotmc:spigot-api` capability, and Gradle rejects them together.

## Decision

Compile `platforms/engine` against `folia-api`, and detect the platform at runtime by reflection. Server APIs are always `compileOnly`.

## Consequences

Platform-specific code lives in its own platform module. Shared modules are `compileOnly` in the platform modules so the engine shades them once.

## Evidence

- [[gradle-multi-project]]
