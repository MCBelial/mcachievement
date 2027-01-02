---
name: add-ai-tool
description: Steps for adding an MCAchievement tool that MCAgents offers under the achievement category.
metadata:
  tags: agents/skill area/tools
  related: "repository-rules async-and-threading"
  updated: "2027-01-02"
---

# Add an AI Tool

Rules this task must keep: `tools` is pure Java with no server type and no MCAgents type, and no
call ever blocks a thread.

## When to Use

- Adding an MCAgents tool in the `achievement` category.

## Steps

1. **Write the action.** Add a case to `common/.../actions/AchievementActions` and put its work in the class of that
   job (`AchievementViews`, `AchievementEditor`, `AchievementGrants`, `RewardCatalog`). It calls `MCAchievementProvider`,
   never the cache or the store, and composes futures.
2. **Declare the tool.** Add an `ActionTool` to `AchievementTools.create`, named `achievement_<snake_case>`, with a JSON
   schema and `true` for confirmation when it changes data.
3. **Add the command too** when a person could run it: `bukkit/.../command/Subcommand`, with its own node.
4. **Declare the node** `mcbelial.mcachievement.tool.<name>` in `bukkit/src/main/resources/plugin.yml`: a child of
   `mcbelial.mcachievement.tool.*` when it defaults to `true`, otherwise of `mcbelial.mcachievement.*` with default op.
5. **Log.** A new storage change gets a case in `AchievementLogEntries`, with a test.
6. **Test.** Add a case to `AchievementToolsTest` and to `PluginDescriptorTest`.
7. **Docs.** Add the tool to the table in `wiki/reference/ai-tools.md`.
8. **Verify** with `./gradlew build`. `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) must be in the environment, because the MCLibs libraries come from GitHub Packages.

## Related

- [[repository-rules|Repository Rules]]
- [[async-and-threading|Async and Threading]]
