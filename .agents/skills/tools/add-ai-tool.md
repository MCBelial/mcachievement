---
name: Add an AI Tool
description: Steps for adding an MCAchievement tool that MCAgents offers under the achievement category.
tags:
  - agents/skill
  - area/tools
related:
  - "[[repository-rules]]"
  - "[[async-and-threading]]"
updated: 2026-12-05
---

# Add an AI Tool

Rules this task must keep: [[repository-rules|Repository Rules]] (`tools` is pure
Java with no MCAgents compile dependency) and
[[async-and-threading|Async and Threading]].

## When to Use

- Adding an MCAgents tool in the `achievement` category.

## Steps

1. **Write the tool.** Add a `public final` class in
   `tools/src/main/java/io/github/mcbelial/mcachievement/tools/` that implements
   `PluginTool`, modelled on `MyProgressTool`. Name it `achievement_<snake_case>` and return
   `List.of(AchievementTools.CATEGORY)` from `getCategories()`.
2. **Reach the server only through `AchievementToolPort`.** Check `port.isReady()` first.
   If the tool needs something the port does not offer, add the method to
   `AchievementToolPort`, implement it in `bukkit/.../bridge/BukkitAchievementToolPort`,
   and add it to the `StubPort` in `AchievementToolsTest`. Compose the port's futures;
   never join them.
3. **Pick the node.** Keep the default `getPermission()`
   (`mcbelial.mcachievement.tool.<name>`) for a tool any player may use. A tool that
   changes progress overrides it with a node such as `AchievementTools.AWARD_PERMISSION`
   and checks it in `execute`, as `AwardAchievementTool` does.
4. **Register it.** Add the tool to `AchievementTools.create`, which
   `MCAgentsToolRegistrar` registers with MCAgents.
5. **Declare the node.** Add the node, with its default, to the `permissions` section of
   all four `platforms/*/src/main/resources/plugin.yml`, as a child of
   `mcbelial.mcachievement.tool.*` when it defaults to `true`, or of
   `mcbelial.mcachievement.*` otherwise.
6. **Test.** Add a case to `AchievementToolsTest`. `ToolPermissionTest` already covers the
   adapter.
7. **Docs.** Add the tool to both tables in `wiki/reference/ai-tools.md`.

## Related

- [[repository-rules|Repository Rules]]
- [[async-and-threading|Async and Threading]]
