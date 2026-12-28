package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Awards achievements: in the cache first, so a player sees an unlock on the next read,
 * and then in the store.
 */
public final class AchievementAwards {

    private final CachedAchievementRegistry definitions;
    private final AchievementCache cache;
    private final Clock clock;
    private final PluginLog log;

    /**
     * @param definitions the loaded achievements
     * @param cache       the progress cache
     * @param clock       supplies unlock times, passed in so tests are deterministic
     * @param log         where every unlock is written
     */
    public AchievementAwards(
            final CachedAchievementRegistry definitions,
            final AchievementCache cache,
            final Clock clock,
            final PluginLog log) {

        this.definitions = Objects.requireNonNull(definitions, "definitions must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.log = Objects.requireNonNull(log, "log must not be null");
    }

    /**
     * @param account       the account to award
     * @param achievementId the achievement to award
     * @return a future completing once saved with the new record, or empty when the
     *         achievement is unknown or already unlocked
     */
    public CompletableFuture<Optional<AchievementProgress>> award(
            final Account account,
            final String achievementId) {

        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");

        if (this.definitions.find(achievementId).isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        final LogContext now = LogContext.current();
        final AchievementProgress unlocked =
                AchievementProgress.locked(account, achievementId).unlockedAt(1, this.clock.instant());
        return this.cache.update(account, records -> withUnlock(records, unlocked))
                .thenApply(changed -> {
                    if (!changed) {
                        return Optional.empty();
                    }
                    now.run(() -> this.log.record(LogDraft.activity("achievement.unlocked").account(account)
                            .with("achievement", achievementId)));
                    return Optional.of(unlocked);
                });
    }

    /** Returns the records with the unlock in place, or the same instance when it already was. */
    private static List<AchievementProgress> withUnlock(
            final List<AchievementProgress> records,
            final AchievementProgress unlocked) {

        final List<AchievementProgress> updated = new ArrayList<>();
        for (final AchievementProgress record : records) {
            if (!record.achievementId().equals(unlocked.achievementId())) {
                updated.add(record);
            } else if (record.isUnlocked()) {
                return records;
            }
        }
        updated.add(unlocked);
        return updated;
    }
}
