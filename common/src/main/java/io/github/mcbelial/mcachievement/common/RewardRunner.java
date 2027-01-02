package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.Reward;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Runs the rewards of an achievement: each is a call of a reward tool, made as the server.
 */
public final class RewardRunner {

    private final Supplier<Optional<AgentService>> agents;
    private final Function<UUID, Optional<String>> playerNames;
    private final PluginLog log;
    private final Consumer<String> warnings;

    /**
     * @param agents      looks the agent service up on each use
     * @param playerNames the name of a player
     * @param log         where every granted and failed reward is written
     * @param warnings    told why a reward failed, for the operator
     */
    public RewardRunner(
            final Supplier<Optional<AgentService>> agents,
            final Function<UUID, Optional<String>> playerNames,
            final PluginLog log,
            final Consumer<String> warnings) {

        this.agents = agents;
        this.playerNames = playerNames;
        this.log = log;
        this.warnings = warnings;
    }

    /**
     * @param account     who unlocked it
     * @param achievement what was unlocked
     * @return a future with one line per reward saying how it went; it never fails
     */
    public CompletableFuture<List<String>> run(final Account account, final Achievement achievement) {
        final List<CompletableFuture<String>> results = achievement.rewards().stream()
                .map(reward -> grant(account, achievement, reward))
                .toList();
        return CompletableFuture.allOf(results.toArray(CompletableFuture[]::new))
                .thenApply(done -> results.stream().map(CompletableFuture::join).toList());
    }

    private CompletableFuture<String> grant(final Account account, final Achievement achievement, final Reward reward) {
        final LogContext context = LogContext.current();
        CompletableFuture<String> answer;
        try {
            answer = context.call(() -> call(account, reward));
        } catch (final RuntimeException failure) {
            answer = CompletableFuture.failedFuture(failure);
        }
        return answer.handle((text, failure) -> {
            // Tools answer a refusal as text that starts with "Error".
            final String problem = failure != null ? "Error: The reward tool failed."
                    : text != null && text.startsWith("Error") ? text : null;
            context.run(() -> this.log.record(LogDraft
                    .activity(problem == null ? "achievement.reward_granted" : "achievement.reward_failed")
                    .severity(problem == null ? LogSeverity.INFO : LogSeverity.WARNING)
                    .account(account).with("achievement", achievement.id()).with("tool", reward.tool())
                    .with("reason", problem)));
            if (problem != null) {
                this.warnings.accept("The reward " + reward.tool() + " of '" + achievement.id() + "' failed for "
                        + this.playerNames.apply(account.uuid()).orElse(account.toString()) + ". " + problem
                        + " Then run /mcachievement reward retry <player> " + achievement.id() + ".");
            }
            return reward.tool() + ": " + (problem == null ? "granted" : problem);
        });
    }

    private CompletableFuture<String> call(final Account account, final Reward reward) {
        final Optional<String> name = AccountTypes.PLAYER.equals(account.type())
                ? this.playerNames.apply(account.uuid()) : Optional.empty();
        if (name.isEmpty()) {
            return CompletableFuture.completedFuture("Error: Rewards go to players, and no player is known for " + account);
        }
        final Optional<AgentTool> tool = this.agents.get().flatMap(service -> service.tool(reward.tool()))
                .filter(found -> found.getCategories().contains(AgentTool.REWARD_CATEGORY));
        if (tool.isEmpty()) {
            return CompletableFuture.completedFuture(
                    "Error: No reward tool of that name; is its plugin and MCAgents running?");
        }
        @SuppressWarnings("unchecked")
        final Map<String, Object> arguments = (Map<String, Object>) named(reward.arguments(), name.get());
        return tool.get().execute(arguments, ToolCaller.SERVER);
    }

    /** Replaces {@code {player}} in every text, also inside maps and lists. */
    private static Object named(final Object value, final String name) {
        if (value instanceof String text) {
            return text.replace("{player}", name);
        }
        if (value instanceof Map<?, ?> map) {
            final Map<String, Object> copy = new LinkedHashMap<>();
            map.forEach((key, entry) -> copy.put(key.toString(), named(entry, name)));
            return copy;
        }
        if (value instanceof List<?> list) {
            return new ArrayList<>(list.stream().map(entry -> named(entry, name)).toList());
        }
        return value;
    }
}
