package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * Awards, revokes and rewards again, for an online player or an account.
 */
final class AchievementGrants {

    private final MCAchievementProvider provider;
    private final ServerView server;

    AchievementGrants(final MCAchievementProvider provider, final ServerView server) {
        this.provider = provider;
        this.server = server;
    }

    CompletableFuture<String> award(final Map<String, Object> arguments) {
        return on(arguments, (account, achievement) -> this.provider.award(account, achievement.id())
                .thenApply(result -> result.isPresent()
                        ? "Awarded '" + achievement.id() + "' to " + account + "."
                        : account + " has already unlocked '" + achievement.id() + "', or its realm is not known."));
    }

    CompletableFuture<String> revoke(final Map<String, Object> arguments) {
        return on(arguments, (account, achievement) -> this.provider.revoke(account, achievement.id())
                .thenApply(revoked -> revoked ? "Revoked '" + achievement.id() + "' from " + account + "."
                        : account + " has no progress with '" + achievement.id() + "'."));
    }

    CompletableFuture<String> retryRewards(final Map<String, Object> arguments) {
        return on(arguments, (account, achievement) -> this.provider.progressOf(account, achievement.id())
                .thenCompose(record -> {
                    if (record.filter(AchievementProgress::isUnlocked).isEmpty()) {
                        return Answers.of("Error: " + account + " has not unlocked '" + achievement.id() + "'.");
                    }
                    if (achievement.rewards().isEmpty()) {
                        return Answers.of("'" + achievement.id() + "' has no reward.");
                    }
                    return this.provider.reward(account, achievement).thenApply(lines -> String.join("\n", lines));
                }));
    }

    private CompletableFuture<String> on(
            final Map<String, Object> arguments,
            final BiFunction<Account, Achievement, CompletableFuture<String>> action) {

        final String id = ToolArguments.text(arguments, "id");
        final Optional<Achievement> achievement = this.provider.definition(id);
        if (achievement.isEmpty()) {
            return Answers.of(Answers.unknown(id));
        }
        final Account account;
        try {
            account = target(arguments);
        } catch (final IllegalArgumentException invalid) {
            return Answers.of("Error: " + invalid.getMessage());
        }
        return action.apply(account, achievement.get());
    }

    private Account target(final Map<String, Object> arguments) {
        final String name = ToolArguments.text(arguments, "player");
        if (!name.isEmpty()) {
            return this.server.onlinePlayer(name).map(Account::player)
                    .orElseThrow(() -> new IllegalArgumentException("No player named '" + name + "' is online."));
        }
        final String type = ToolArguments.text(arguments, "account_type");
        final String uuid = ToolArguments.text(arguments, "account_uuid");
        if (type.isEmpty() || uuid.isEmpty()) {
            throw new IllegalArgumentException("Give either player, or account_type and account_uuid.");
        }
        if (!AccountTypes.isValid(type)) {
            throw new IllegalArgumentException("account_type must be lower-case snake_case, such as player.");
        }
        try {
            return new Account(type, UUID.fromString(uuid));
        } catch (final IllegalArgumentException notAUuid) {
            throw new IllegalArgumentException("account_uuid is not a UUID.");
        }
    }
}
