package io.github.mcbelial.mcachievement.common.cache;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The RAM cache in front of a {@link AchievementStore}.
 *
 * <p>This is the point of the module: a caller that asks about a player already in the
 * cache gets an answer without the storage layer being consulted at all. Only a genuine
 * miss reaches the backend, and a miss is filled at most once even if several callers ask
 * for the same player concurrently — the in-flight future is published, not the value.
 *
 * <p><strong>Every structure here is concurrent</strong> because Folia runs regions in
 * parallel and two of them can ask about the same player at the same moment. Nothing
 * hands out a live view: callers receive immutable snapshots, so a mutation elsewhere
 * cannot be observed mid-read.
 *
 * <p>An eviction is not a correctness event. A player evicted under memory pressure is
 * simply loaded again on the next request, which is slower and no worse.
 */
public final class AchievementCache {

    private final Map<UUID, List<AchievementProgress>> entries = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<List<AchievementProgress>>> loading = new ConcurrentHashMap<>();
    private final AchievementStore store;

    /**
     * Creates a cache over the given backend.
     *
     * @param store the backend consulted on a miss
     */
    public AchievementCache(final AchievementStore store) {
        this.store = Objects.requireNonNull(store, "store must not be null");
    }

    /**
     * Returns a player's progress, from the cache when possible.
     *
     * @param playerId the player to look up
     * @return a future completing with an immutable snapshot, never {@code null}
     */
    public CompletableFuture<List<AchievementProgress>> get(final UUID playerId) {
        final List<AchievementProgress> cached = this.entries.get(playerId);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        // computeIfAbsent is atomic per key, so two concurrent misses for the same player
        // share one load rather than both hitting storage. The value published is the
        // future, never the loaded list — a partially-built list would be visible.
        return this.loading.computeIfAbsent(
                playerId,
                id -> this.store.loadProgress(id)
                        .thenApply(records -> List.copyOf(records))
                        .whenComplete((records, failure) -> {
                            this.loading.remove(id);
                            if (failure == null) {
                                this.entries.put(id, records);
                            }
                        }));
    }

    /**
     * Returns a player's progress, mapping each record through a function.
     *
     * <p>For a caller that wants one field out of every record. Mapping is applied to the
     * snapshot, so it cannot observe a half-updated player.
     *
     * @param playerId the player to look up
     * @param mapper   applied to each record
     * @param <T>      the mapped type
     * @return a future completing with an immutable list
     */
    public <T> CompletableFuture<List<T>> map(
            final UUID playerId,
            final Function<AchievementProgress, T> mapper) {

        return get(playerId).thenApply(records -> records.stream().map(mapper).toList());
    }

    /**
     * Replaces a player's cached records, RAM-first.
     *
     * <p>Callers update the cache before flushing so the player sees their change
     * immediately; the storage write is a separate, asynchronous step. A failure there
     * costs durability, not correctness of what the player was just shown.
     *
     * @param playerId the player whose records changed
     * @param records  the new records
     */
    public void put(final UUID playerId, final List<AchievementProgress> records) {
        this.entries.put(
                Objects.requireNonNull(playerId, "playerId must not be null"),
                List.copyOf(records));
    }

    /**
     * Applies a change to a player's cached records, RAM-first.
     *
     * <p>Computed inside {@link ConcurrentHashMap#compute} so a concurrent write to the
     * same player cannot be lost — the update is applied to whatever is there at commit
     * time, not to a copy read before it.
     *
     * @param playerId the player whose records changed
     * @param updater  applied to the current snapshot
     * @return the new snapshot
     */
    public List<AchievementProgress> update(
            final UUID playerId,
            final Function<List<AchievementProgress>, List<AchievementProgress>> updater) {

        return this.entries.compute(playerId, (id, current) -> {
            final List<AchievementProgress> base = current == null ? List.of() : current;
            return List.copyOf(updater.apply(base));
        });
    }

    /**
     * Looks up one record in a player's cached progress.
     *
     * @param playerId      the player to look in
     * @param achievementId the achievement to find
     * @return a future completing with the record, or empty when absent
     */
    public CompletableFuture<Optional<AchievementProgress>> get(
            final UUID playerId,
            final String achievementId) {

        return get(playerId).thenApply(records -> records.stream()
                .filter(record -> record.achievementId().equals(achievementId))
                .findFirst());
    }

    /**
     * Drops a player from the cache, for example when they disconnect.
     *
     * @param playerId the player to evict
     */
    public void invalidate(final UUID playerId) {
        this.entries.remove(playerId);
        this.loading.remove(playerId);
    }

    /**
     * Returns how many players are currently cached.
     *
     * @return the cache size
     */
    public int size() {
        return this.entries.size();
    }

    /**
     * Empties the cache, for example at shutdown.
     */
    public void clear() {
        this.entries.clear();
        this.loading.clear();
    }
}
