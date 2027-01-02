package io.github.mcbelial.mcachievement.bukkit.bridge;

import io.github.mcbelial.mcachievement.common.actions.AchievementActions;
import io.github.mcbelial.mcachievement.common.actions.ServerView;
import io.github.mcbelial.mcachievement.tools.AchievementToolPort;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * {@link AchievementToolPort} over the actions.
 *
 * @param plugin  the MCAchievement plugin, to know whether it is still enabled
 * @param server  checks permissions
 * @param actions does the work
 */
public record ActionToolPort(Plugin plugin, ServerView server, AchievementActions actions) implements AchievementToolPort {

    @Override
    public boolean isReady() {
        return this.plugin.isEnabled();
    }

    @Override
    public boolean isAllowed(ToolCaller caller, String permission) {
        return caller.isServer()
                || caller.playerUuid().map(uuid -> this.server.hasPermission(uuid, permission)).orElse(false);
    }

    @Override
    public CompletableFuture<String> run(String action, ToolCaller caller, Map<String, Object> arguments) {
        return this.actions.run(action, caller, arguments);
    }
}
