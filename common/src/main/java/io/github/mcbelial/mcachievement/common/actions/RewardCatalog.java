package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The reward tools of other plugins. The AI gets their names first and one schema at a time,
 * so their descriptions and schemas do not fill every conversation.
 */
final class RewardCatalog {

    private static final String NO_AGENTS = "Rewards need the MCAgents plugin, which is not running.";
    private static final int MAX_SUMMARY = 120;

    private final Supplier<Optional<AgentService>> agents;
    private final ServerView server;

    RewardCatalog(final Supplier<Optional<AgentService>> agents, final ServerView server) {
        this.agents = agents;
        this.server = server;
    }

    String list() {
        final Optional<AgentService> service = this.agents.get();
        if (service.isEmpty()) {
            return "Error: " + NO_AGENTS;
        }
        final List<AgentTool> tools = service.get().tools(AgentTool.REWARD_CATEGORY);
        if (tools.isEmpty()) {
            return "No plugin offers a reward.";
        }
        final StringBuilder out = new StringBuilder("Reward tools:");
        tools.forEach(tool -> out.append("\n- ").append(tool.getName()).append(": ").append(summary(tool)));
        return out.toString();
    }

    String schema(final String name) {
        return find(name).map(tool -> tool.getName() + ": " + tool.getDescription() + "\nArguments: "
                        + tool.getParametersJsonSchema() + "\nUse {player} where the player's name goes.")
                .orElseGet(() -> "Error: " + (this.agents.get().isEmpty() ? NO_AGENTS : "No reward tool '" + name + "'."));
    }

    /** {@return why the caller may not make this tool a reward, or null when they may} */
    String refusal(final ToolCaller caller, final String name) {
        if (this.agents.get().isEmpty()) {
            return NO_AGENTS;
        }
        final Optional<AgentTool> tool = find(name);
        if (tool.isEmpty()) {
            return "No reward tool '" + name + "'.";
        }
        final String node = tool.get().getPermission();
        final boolean allowed = caller.isServer() || caller.playerUuid()
                .map(uuid -> this.server.hasPermission(uuid, node)).orElse(false);
        return allowed ? null : "You need the permission " + node + " to reward with " + name + ".";
    }

    private Optional<AgentTool> find(final String name) {
        return this.agents.get().flatMap(service -> service.tool(name))
                .filter(tool -> tool.getCategories().contains(AgentTool.REWARD_CATEGORY));
    }

    private static String summary(final AgentTool tool) {
        final String first = tool.getDescription().split("(?<=\\.)\\s|\\R", 2)[0];
        return first.length() <= MAX_SUMMARY ? first : first.substring(0, MAX_SUMMARY);
    }
}
