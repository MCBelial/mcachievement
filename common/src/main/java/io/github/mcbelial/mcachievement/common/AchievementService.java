package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.account.PlayerAccounts;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;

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
 * The implementation of {@link MCAchievementProvider} that the engine hands to consumers.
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
    private final AchievementStore store;
    private final Clock clock;
    private final PlayerAccounts accounts;

    /**
     * Creates a service.
     *
     * @param registry the loaded definitions
     * @param cache    the RAM cache
     * @param store    the backend used for flushes
     * @param clock    supplies unlock timestamps, injected so tests are deterministic
     * @param accounts resolves the account a player's progress belongs to
     */
    public AchievementService(
            final AchievementRegistry registry,
            final AchievementCache cache,
            final AchievementStore store,
            final Clock clock,
            final PlayerAccounts accounts) {

        this.registry = Objects.requireNonNull(registry, "registry must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.store = Objects.requireNonNull(store, "store must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.accounts = Objects.requireNonNull(accounts, "accounts must not be null");
    }

    @Override
    public AchievementRegistry registry() {
        return this.registry;
    }

    @Override
    public CompletableFuture<Account> accountOf(final UUID playerUuid) {
        Objects.requireNonNull(playerUuid, "playerUuid must not be null");
        return this.accounts.of(playerUuid);
    }

    /**
     * Names the account type players resolve to: {@code identity} with MCIdentity bound,
     * {@code player} otherwise.
     *
     * @return the account type
     */
    public String accountType() {
        return this.accounts.type();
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

        return this.cache.get(account)
                .thenApply(records -> this.unlock(account, achievementId, records))
                .thenCompose(unlocked -> {
                    if (unlocked.isEmpty()) {
                        return CompletableFuture.<Optional<AchievementProgress>>completedFuture(Optional.empty());
                    }
                    // The player already sees the unlock — the cache was updated by
                    // unlock() above. The returned future tracks durability, which is what
                    // a caller that must not lose the award waits on. Composed rather than
                    // joined: waiting here would put a blocking call on whichever thread
                    // completed the cache read.
                    return this.cache.get(account)
                            .thenCompose(snapshot -> this.store.saveProgress(account, snapshot))
                            .thenApply(ignored -> unlocked);
                });
    }

    /**
     * Applies an unlock to the RAM cache, synchronously and without storage.
     *
     * <p>Kept separate from {@link #award} so the future chain above stays readable and
     * so this step — the part that decides whether the award happens at all — has no
     * asynchronous machinery around it.
     *
     * @param account       the account being awarded
     * @param achievementId the achievement being unlocked
     * @param records       the account's current snapshot, used for the duplicate check
     * @return the new record, or empty when it was already unlocked
     */
    private Optional<AchievementProgress> unlock(
            final Account account,
            final String achievementId,
            final List<AchievementProgress> records) {

        final boolean alreadyUnlocked = records.stream()
                .anyMatch(record -> record.achievementId().equals(achievementId)
                        && record.isUnlocked());

        if (alreadyUnlocked) {
            return Optional.empty();
        }

        return this.cache.update(account, current -> {
            final List<AchievementProgress> updated = new ArrayList<>(current);
            updated.removeIf(record -> record.achievementId().equals(achievementId));
            updated.add(AchievementProgress.locked(account, achievementId)
                    .unlockedAt(1, this.clock.instant()));
            return updated;
        }).stream()
                .filter(record -> record.achievementId().equals(achievementId))
                .findFirst();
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
     * <p>Called at logout and on the periodic flush. Returns a future so the caller can
     * await durability at shutdown without blocking a game thread.
     *
     * @param account the account to flush
     * @return a future completing when the write is durable
     */
    public CompletableFuture<Void> flush(final Account account) {
        return this.cache.get(account).thenCompose(records -> this.store.saveProgress(account, records));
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
