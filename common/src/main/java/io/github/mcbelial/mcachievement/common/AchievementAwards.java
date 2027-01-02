package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Awards achievements: in the cache first, so a player sees an unlock on the next read,
 * and then in the store.
 */
public final class AchievementAwards {

    private final CachedAchievementRegistry definitions;
    private final AchievementCache cache;
    private final AccountScopes scopes;
    private final RewardRunner rewards;
    private final Clock clock;
    private final PluginLog log;
    private final BiConsumer<Account, String> messages;

    /**
     * @param definitions the loaded achievements
     * @param cache       the progress cache
     * @param scopes      which scope an account is in
     * @param rewards     runs what an unlock gives
     * @param clock       supplies unlock times, passed in so tests are deterministic
     * @param log         where every unlock is written
     * @param messages    shows a text to an account that is an online player
     */
    public AchievementAwards(
            final CachedAchievementRegistry definitions,
            final AchievementCache cache,
            final AccountScopes scopes,
            final RewardRunner rewards,
            final Clock clock,
            final PluginLog log,
            final BiConsumer<Account, String> messages) {

        this.definitions = Objects.requireNonNull(definitions, "definitions must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.scopes = Objects.requireNonNull(scopes, "scopes must not be null");
        this.rewards = Objects.requireNonNull(rewards, "rewards must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.log = Objects.requireNonNull(log, "log must not be null");
        this.messages = Objects.requireNonNull(messages, "messages must not be null");
    }

    /**
     * @param account       the account to award
     * @param achievementId the achievement to award
     * @return a future completing once saved with the new record, or empty when the
     *         achievement is unknown, already unlocked, or the account's scope is not known
     */
    public CompletableFuture<Optional<AchievementProgress>> award(
            final Account account,
            final String achievementId) {

        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");

        final Optional<Achievement> achievement = this.definitions.find(achievementId);
        final Optional<String> scope = this.scopes.of(account);
        if (achievement.isEmpty() || scope.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        final LogContext now = LogContext.current();
        final AchievementProgress[] unlocked = new AchievementProgress[1];
        return this.cache.update(account, records -> {
            final AchievementProgress record = ProgressRecords.find(records, account, achievementId, scope.get());
            if (record.isUnlocked()) {
                return records;
            }
            final AchievementProgress done = record.unlockedAt(achievement.get().goal(), this.clock.instant());
            unlocked[0] = done;
            return ProgressRecords.with(records, done);
        }).thenApply(changed -> {
            if (!changed) {
                return Optional.empty();
            }
            now.run(() -> announce(account, achievement.get(), scope.get()));
            return Optional.ofNullable(unlocked[0]);
        });
    }

    /** Writes an unlock to the log, tells the player and gives its rewards. */
    void announce(final Account account, final Achievement achievement, final String scope) {
        this.log.record(LogDraft.activity("achievement.unlocked").account(account)
                .with("achievement", achievement.id()).with("scope", scope.isEmpty() ? null : scope));
        this.messages.accept(account, "Achievement unlocked: " + achievement.name());
        this.rewards.run(account, achievement);
    }
}
