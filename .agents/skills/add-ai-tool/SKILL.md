---
name: add-ai-tool
description: Steps for adding an MCAchievement tool that MCAgents offers under the achievement category.
metadata:
  tags: agents/skill area/tools
  related: "repository-rules async-and-threading"
  updated: "2026-12-25"
---

# Add an AI Tool

Rules this task must keep: `tools` is pure Java with no server type and no MCAgents type, and no
call ever blocks a thread.

## When to Use

- Adding an MCAgents tool in the `achievement` category.

## Steps

1. **Write the tool.** Add a `public final` class in
   `tools/src/main/java/io/github/mcbelial/mcachievement/tools/` that implements
   the MCLibs `AgentTool`, modelled on `MyProgressTool`. Name it `achievement_<snake_case>` and return
   `List.of(AchievementTools.CATEGORY)` from `getCategories()`.
2. **Reach the server only through `AchievementToolPort`.** Check `port.isReady()` first.
   If the tool needs something the port does not offer, add the method to
   `AchievementToolPort`, implement it in `bukkit/.../bridge/BukkitAchievementToolPort`,
   and add it to the `StubPort` in `AchievementToolsTest`. Compose the port's futures;
   never join them. The port calls `MCAchievementProvider`, never the cache or the store.
3. **Pick the node.** Return `mcbelial.mcachievement.tool.<name>` from `getPermission()` for a
   tool any player may use. A tool that changes progress returns a node such as `AchievementTools.AWARD_PERMISSION`
   and checks it in `execute`, and returns `true` from `needsConfirmation()`, as `AwardAchievementTool` does.
4. **Register it.** Add the tool to `AchievementTools.create`, which
   `MCAchievementLifecycle` registers with MCAgents.
5. **Declare the node.** Add the node, with its default, to the `permissions` section of
   `bukkit/src/main/resources/plugin.yml`, as a child of
   `mcbelial.mcachievement.tool.*` when it defaults to `true`, or of
   `mcbelial.mcachievement.*` otherwise.
6. **Test.** Add a case to `AchievementToolsTest`. Add its node to
   `ToolPermissionTest` and `PluginDescriptorTest`.
7. **Docs.** Add the tool to both tables in `wiki/reference/ai-tools.md`.
8. **Verify** with `./gradlew build`. `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) must be in the environment, because the MCLibs libraries come from GitHub Packages.

## Related

- [[repository-rules|Repository Rules]]
- [[async-and-threading|Async and Threading]]
