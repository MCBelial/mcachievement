package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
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
 * a player sees their unlock on the next read even though the write is still in flight;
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

    /**
     * Creates a service.
     *
     * @param registry the loaded definitions
     * @param cache    the RAM cache
     * @param store    the backend used for flushes
     * @param clock    supplies unlock timestamps, injected so tests are deterministic
     */
    public AchievementService(
            final AchievementRegistry registry,
            final AchievementCache cache,
            final AchievementStore store,
            final Clock clock) {

        this.registry = Objects.requireNonNull(registry, "registry must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.store = Objects.requireNonNull(store, "store must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public AchievementRegistry registry() {
        return this.registry;
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> progressOf(final UUID playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        return this.cache.get(playerId);
    }

    @Override
    public CompletableFuture<Optional<AchievementProgress>> progressOf(
            final UUID playerId,
            final String achievementId) {

        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");
        return this.cache.get(playerId, achievementId);
    }

    @Override
    public CompletableFuture<Set<String>> unlockedOf(final UUID playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        return this.cache.get(playerId).thenApply(records -> records.stream()
                .filter(AchievementProgress::isUnlocked)
                .map(AchievementProgress::achievementId)
                .collect(Collectors.toUnmodifiableSet()));
    }

    @Override
    public CompletableFuture<Optional<AchievementProgress>> award(
            final UUID playerId,
            final String achievementId) {

        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");

        if (this.registry.find(achievementId).isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        return this.cache.get(playerId)
                .thenApply(records -> this.unlock(playerId, achievementId, records))
                .thenCompose(unlocked -> {
                    if (unlocked.isEmpty()) {
                        return CompletableFuture.<Optional<AchievementProgress>>completedFuture(Optional.empty());
                    }
                    // The player already sees the unlock — the cache was updated by
                    // unlock() above. The returned future tracks durability, which is what
                    // a caller that must not lose the award waits on. Composed rather than
                    // joined: waiting here would put a blocking call on whichever thread
                    // completed the cache read.
                    return this.cache.get(playerId)
                            .thenCompose(snapshot -> this.store.saveProgress(playerId, snapshot))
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
     * @param playerId      the player being awarded
     * @param achievementId the achievement being unlocked
     * @param records       the player's current snapshot, used for the duplicate check
     * @return the new record, or empty when it was already unlocked
     */
    private Optional<AchievementProgress> unlock(
            final UUID playerId,
            final String achievementId,
            final List<AchievementProgress> records) {

        final boolean alreadyUnlocked = records.stream()
                .anyMatch(record -> record.achievementId().equals(achievementId)
                        && record.isUnlocked());

        if (alreadyUnlocked) {
            return Optional.empty();
        }

        return this.cache.update(playerId, current -> {
            final List<AchievementProgress> updated = new ArrayList<>(current);
            updated.removeIf(record -> record.achievementId().equals(achievementId));
            updated.add(AchievementProgress.locked(playerId, achievementId)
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
    public CompletableFuture<Integer> scoreOf(final UUID playerId) {
        return unlockedOf(playerId).thenApply(this.registry::scoreOf);
    }

    /**
     * Flushes a player's cached records to storage.
     *
     * <p>Called at logout and on the periodic flush. Returns a future so the caller can
     * await durability at shutdown without blocking a game thread.
     *
     * @param playerId the player to flush
     * @return a future completing when the write is durable
     */
    public CompletableFuture<Void> flush(final UUID playerId) {
        return this.cache.get(playerId).thenCompose(records -> this.store.saveProgress(playerId, records));
    }

    /**
     * Drops a player from the cache, for example at logout.
     *
     * @param playerId the player to evict
     */
    public void forget(final UUID playerId) {
        this.cache.invalidate(playerId);
    }
}
