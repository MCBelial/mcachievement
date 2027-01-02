package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Every action of MCAchievement by name. Whoever calls it has checked the node of the
 * command or the tool.
 */
public final class AchievementActions {

    /** Who holds it sees hidden achievements and rewards. */
    private static final String EDITOR = "mcbelial.mcachievement.command.edit";

    private final AchievementViews views;
    private final AchievementEditor editor;
    private final AchievementGrants grants;
    private final RewardCatalog catalog;

    /**
     * @param provider the API
     * @param server   what the server knows
     * @param agents   looks the agent service up on each use
     */
    public AchievementActions(
            final MCAchievementProvider provider,
            final ServerView server,
            final Supplier<Optional<AgentService>> agents) {

        final Predicate<ToolCaller> editors = caller -> caller.isServer()
                || caller.playerUuid().map(uuid -> server.hasPermission(uuid, EDITOR)).orElse(false);
        this.views = new AchievementViews(provider, editors);
        this.catalog = new RewardCatalog(agents, server);
        this.editor = new AchievementEditor(provider, server, this.catalog);
        this.grants = new AchievementGrants(provider, server);
    }

    /**
     * @param player a player, online or not
     * @return a future with their progress in every realm, hidden achievements included, for an operator
     */
    public CompletableFuture<String> progressOf(final UUID player) {
        return this.views.of(player);
    }

    /**
     * @param action    the action, such as {@code create}
     * @param caller    who asks
     * @param arguments what they gave
     * @return a future with the answer, which starts with {@code Error} when refused; it never fails
     */
    public CompletableFuture<String> run(
            final String action,
            final ToolCaller caller,
            final Map<String, Object> arguments) {

        final CompletableFuture<String> answer = switch (action) {
            case "list" -> this.views.list(caller);
            case "progress" -> this.views.mine(caller);
            case "info" -> this.views.info(caller, ToolArguments.text(arguments, "id"));
            case "create" -> this.editor.create(caller, arguments);
            case "edit" -> this.editor.edit(caller, arguments);
            case "delete" -> this.editor.delete(ToolArguments.text(arguments, "id"));
            case "award" -> this.grants.award(arguments);
            case "revoke" -> this.grants.revoke(arguments);
            case "retry" -> this.grants.retryRewards(arguments);
            case "rewards" -> Answers.of(this.catalog.list());
            case "reward_schema" -> Answers.of(this.catalog.schema(ToolArguments.text(arguments, "tool")));
            default -> throw new IllegalArgumentException("unknown action " + action);
        };
        return answer.exceptionally(failure -> "Error: The storage did not answer. Try again later.");
    }
}
