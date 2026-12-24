package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code achievement_award} — awards one achievement to an online player or to an account.
 *
 * <p>The one tool that changes state, so it fails closed: the caller must be the server
 * itself, or an online player holding {@link AchievementTools#AWARD_PERMISSION} (default
 * op). A player target is resolved to their player account.
 */
public final class AwardAchievementTool implements AgentTool {

    static final String ACHIEVEMENT = "achievement_id";
    static final String PLAYER = "player";
    static final String ACCOUNT_TYPE = "account_type";
    static final String ACCOUNT_UUID = "account_uuid";

    private final AchievementToolPort port;

    /**
     * @param port the view the tool works through
     */
    public AwardAchievementTool(AchievementToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "achievement_award";
    }

    @Override
    public String getDescription() {
        return "Awards one achievement (MCAchievement) to an online player, by name, or to an account given as "
                + "account_type + account_uuid. Only the server or a player with the award permission may use it. "
                + "Use achievement_list for the ids.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"" + ACHIEVEMENT + "\": {\"type\": \"string\", \"description\": \"The achievement id.\"},"
                + "\"" + PLAYER + "\": {\"type\": \"string\", \"description\": \"An online player's name.\"},"
                + "\"" + ACCOUNT_TYPE + "\": {\"type\": \"string\", \"description\": "
                + "\"Instead of player: the account type, such as player or clan.\"},"
                + "\"" + ACCOUNT_UUID + "\": {\"type\": \"string\", \"description\": "
                + "\"Instead of player: the account UUID.\"}"
                + "}, \"required\": [\"" + ACHIEVEMENT + "\"]}";
    }

    @Override
    public List<String> getCategories() {
        return List.of(AchievementTools.CATEGORY);
    }

    /**
     * Gates the tool on the node its own action already requires, so a player
     * without it is never offered the tool.
     *
     * @return the node.
     */
    @Override
    public String getPermission() {
        return AchievementTools.AWARD_PERMISSION;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        if (!this.port.isReady()) {
            return done("Error: MCAchievement is not running right now.");
        }
        if (!allowed(caller)) {
            return done("Error: Awarding achievements needs the " + AchievementTools.AWARD_PERMISSION
                    + " permission.");
        }
        String id = ToolArguments.text(arguments, ACHIEVEMENT);
        if (id.isEmpty()) {
            return done("Error: Give the achievement_id to award.");
        }
        if (this.port.definitions().stream().noneMatch(achievement -> achievement.id().equals(id))) {
            return done("Error: Unknown achievement '" + id + "'. Use achievement_list for the ids.");
        }
        Account account;
        try {
            account = target(arguments);
        } catch (IllegalArgumentException invalid) {
            return done("Error: " + invalid.getMessage());
        }
        return this.port.award(account, id)
                .thenApply(result -> result.isPresent()
                        ? "Awarded '" + id + "' to " + account + "."
                        : account + " has already unlocked '" + id + "'.")
                .exceptionally(failure -> "Error: Could not award the achievement right now. Try again later.");
    }

    private boolean allowed(ToolCaller caller) {
        if (caller.isServer()) {
            return true;
        }
        Optional<UUID> player = caller.playerUuid();
        return player.isPresent() && this.port.isOnlinePlayer(player.get())
                && this.port.hasPermission(player.get(), AchievementTools.AWARD_PERMISSION);
    }

    private Account target(Map<String, Object> arguments) {
        String name = ToolArguments.text(arguments, PLAYER);
        if (!name.isEmpty()) {
            return this.port.onlinePlayer(name).map(Account::player)
                    .orElseThrow(() -> new IllegalArgumentException("No player named '" + name + "' is online."));
        }
        String type = ToolArguments.text(arguments, ACCOUNT_TYPE);
        String uuid = ToolArguments.text(arguments, ACCOUNT_UUID);
        if (type.isEmpty() || uuid.isEmpty()) {
            throw new IllegalArgumentException("Give either player, or account_type and account_uuid.");
        }
        if (!AccountTypes.isValid(type)) {
            throw new IllegalArgumentException("account_type must be lower-case snake_case, such as player.");
        }
        try {
            return new Account(type, UUID.fromString(uuid));
        } catch (IllegalArgumentException notAUuid) {
            throw new IllegalArgumentException("account_uuid is not a UUID.");
        }
    }

    private static CompletableFuture<String> done(String text) {
        return CompletableFuture.completedFuture(text);
    }
}
