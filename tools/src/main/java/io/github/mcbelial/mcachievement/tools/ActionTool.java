package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** One action of MCAchievement as an AI tool. It checks its own node again, so it fails closed. */
record ActionTool(
        AchievementToolPort port,
        String action,
        String getName,
        String getDescription,
        String getParametersJsonSchema,
        boolean needsConfirmation
) implements AgentTool {

    @Override
    public List<String> getCategories() {
        // Awarding can be the reward of another plugin, such as a quest.
        return this.action.equals("award") ? List.of(AchievementTools.CATEGORY, AgentTool.REWARD_CATEGORY)
                : List.of(AchievementTools.CATEGORY);
    }

    @Override
    public String getPermission() {
        return "mcbelial.mcachievement.tool." + this.getName;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        if (!this.port.isReady()) {
            return CompletableFuture.completedFuture("Error: MCAchievement is not running right now.");
        }
        if (!this.port.isAllowed(caller, getPermission())) {
            return CompletableFuture.completedFuture("Error: This needs the " + getPermission() + " permission.");
        }
        return this.port.run(this.action, caller, arguments);
    }
}
