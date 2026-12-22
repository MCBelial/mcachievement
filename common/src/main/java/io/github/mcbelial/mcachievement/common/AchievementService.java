package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcengine.mclibs.api.account.Account;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * The implementation of {@link MCAchievementProvider} that the plugin hands to consumers.
 *
 * <p>RAM-first throughout. {@link #award} updates the cache before it touches storage, so
 * a player sees an unlock on the next read even though the write is still in flight;
 * the returned future completes when the write is durable, which a caller who only wants
 * the immediate effect does not have to wait for.
 *
 * <p>Nothing here blocks. A cache hit completes inline; a miss hands off to the backend's
 * future, and no path calls {@code join()} or {@code get()}.
 */
public final class AchievementService implements MCAchievementProvider {

    private final AchievementRegistry registry;
    private final AchievementCache cache;
    private final Clock clock;

    /**
     * Creates a service.
     *
     * @param registry the loaded definitions
     * @param cache    the RAM cache
     * @param clock    supplies unlock timestamps, injected so tests are deterministic
     */
    public AchievementService(
            final AchievementRegistry registry,
            final AchievementCache cache,
            final Clock clock) {

        this.registry = Objects.requireNonNull(registry, "registry must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public AchievementRegistry registry() {
        return this.registry;
    }

    @Override
    public CompletableFuture<Account> accountOf(final UUID playerUuid) {
        return CompletableFuture.completedFuture(Account.player(playerUuid));
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> progressOf(final Account account) {
        Objects.requireNonNull(account, "account must not be null");
        return this.cache.get(account);
    }

    @Override
    public CompletableFuture<Optional<AchievementProgress>> progressOf(
            final Account account,
            final String achievementId) {

        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");
        return this.cache.get(account, achievementId);
    }

    @Override
    public CompletableFuture<Set<String>> unlockedOf(final Account account) {
        Objects.requireNonNull(account, "account must not be null");
        return this.cache.get(account).thenApply(records -> records.stream()
                .filter(AchievementProgress::isUnlocked)
                .map(AchievementProgress::achievementId)
                .collect(Collectors.toUnmodifiableSet()));
    }

    @Override
    public CompletableFuture<Optional<AchievementProgress>> award(
            final Account account,
            final String achievementId) {

        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");

        if (this.registry.find(achievementId).isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        final AchievementProgress unlocked =
                AchievementProgress.locked(account, achievementId).unlockedAt(1, this.clock.instant());
        return this.cache.update(account, records -> withUnlock(records, unlocked))
                .thenApply(changed -> changed ? Optional.of(unlocked) : Optional.empty());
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

    @Override
    public Optional<Achievement> definition(final String achievementId) {
        return this.registry.find(achievementId);
    }

    @Override
    public CompletableFuture<Integer> scoreOf(final Account account) {
        return unlockedOf(account).thenApply(this.registry::scoreOf);
    }

    /**
     * Flushes an account's cached records to storage.
     *
     * <p>Called at logout.
     *
     * @param account the account to flush
     * @return a future completing when the write is durable
     */
    public CompletableFuture<Void> flush(final Account account) {
        return this.cache.flush(account);
    }

    /**
     * Drops an account from the cache, for example at logout.
     *
     * @param account the account to evict
     */
    public void forget(final Account account) {
        this.cache.invalidate(account);
    }
}
