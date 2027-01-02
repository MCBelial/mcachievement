package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Counts what players do towards achievements. A count stays in memory until the next
 * flush; an unlock is written at once.
 */
public final class TriggerCounter {

    private final CachedAchievementRegistry definitions;
    private final AchievementCache cache;
    private final AccountScopes scopes;
    private final AchievementAwards awards;
    private final Clock clock;
    private final PluginLog log;

    /**
     * @param definitions the loaded achievements
     * @param cache       the progress cache
     * @param scopes      which scope an account is in
     * @param awards      announces an unlock
     * @param clock       supplies unlock times
     * @param log         where milestones are written
     */
    public TriggerCounter(
            final CachedAchievementRegistry definitions,
            final AchievementCache cache,
            final AccountScopes scopes,
            final AchievementAwards awards,
            final Clock clock,
            final PluginLog log) {

        this.definitions = definitions;
        this.cache = cache;
        this.scopes = scopes;
        this.awards = awards;
        this.clock = clock;
        this.log = log;
    }

    /**
     * @param account the account
     * @param type    what happened
     * @param target  what it happened to, such as {@code zombie}; empty for a join
     * @param amount  how often, 1 or more
     * @return a future completing once it is counted and any unlock is saved
     */
    public CompletableFuture<Void> count(
            final Account account,
            final TriggerType type,
            final String target,
            final int amount) {

        final List<Achievement> counting = this.definitions.triggeredBy(type, target);
        final Optional<String> scope = counting.isEmpty() ? Optional.empty() : this.scopes.of(account);
        if (scope.isEmpty() || amount < 1) {
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.allOf(counting.stream()
                .map(achievement -> count(account, achievement, scope.get(), amount))
                .toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<Void> count(
            final Account account,
            final Achievement achievement,
            final String scope,
            final int amount) {

        // Before and after, written by the change that runs once.
        final AchievementProgress[] change = new AchievementProgress[2];
        return this.cache.hold(account, records -> {
            final AchievementProgress record = ProgressRecords.find(records, account, achievement.id(), scope);
            if (record.isUnlocked()) {
                return records;
            }
            final int count = (int) Math.min(achievement.goal(), (long) record.count() + amount);
            final AchievementProgress next = count >= achievement.goal()
                    ? record.unlockedAt(achievement.goal(), this.clock.instant()) : record.counted(count);
            change[0] = record;
            change[1] = next;
            return ProgressRecords.with(records, next);
        }).thenCompose(done -> {
            if (change[1] == null) {
                return CompletableFuture.completedFuture(null);
            }
            if (!change[1].isUnlocked()) {
                milestone(account, achievement, change[0].count(), change[1].count());
                return CompletableFuture.completedFuture(null);
            }
            this.awards.announce(account, achievement, scope);
            return this.cache.flush(account);
        });
    }

    /** Logs each quarter of the way. */
    private void milestone(final Account account, final Achievement achievement, final int before, final int after) {
        if (after * 4L / achievement.goal() > before * 4L / achievement.goal()) {
            this.log.record(LogDraft.activity("achievement.progress").account(account)
                    .with("achievement", achievement.id()).with("count", after).with("goal", achievement.goal()));
        }
    }
}
