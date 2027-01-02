package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** The platform-free view of MCAchievement that the AI tools work through. */
public interface AchievementToolPort {

    /** {@return whether the plugin is running} */
    boolean isReady();

    /** {@return whether the caller is the server, or an online player holding the node} */
    boolean isAllowed(ToolCaller caller, String permission);

    /** {@return the answer of an action, which the command of the same name gives too} */
    CompletableFuture<String> run(String action, ToolCaller caller, Map<String, Object> arguments);
}
