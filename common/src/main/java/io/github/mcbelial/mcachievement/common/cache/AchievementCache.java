package io.github.mcbelial.mcachievement.common.cache;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The RAM cache in front of a {@link AchievementStore}.
 *
 * <p>This is the point of the module: a caller that asks about an account already in the
 * cache gets an answer without the storage layer being consulted at all. Only a genuine
 * miss reaches the backend, and a miss is filled at most once even if several callers ask
 * for the same account concurrently — the in-flight future is published, not the value.
 *
 * <p><strong>Every structure here is concurrent</strong> because Folia runs regions in
 * parallel and two of them can ask about the same account at the same moment. Nothing
 * hands out a live view: callers receive immutable snapshots, so a mutation elsewhere
 * cannot be observed mid-read.
 *
 * <p>An eviction is not a correctness event. An account evicted under memory pressure is
 * simply loaded again on the next request, which is slower and no worse.
 */
public final class AchievementCache {

    private final Map<Account, List<AchievementProgress>> entries = new ConcurrentHashMap<>();
    private final Map<Account, CompletableFuture<List<AchievementProgress>>> loading = new ConcurrentHashMap<>();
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
     * Returns an account's progress, from the cache when possible.
     *
     * @param account the account to look up
     * @return a future completing with an immutable snapshot, never {@code null}
     */
    public CompletableFuture<List<AchievementProgress>> get(final Account account) {
        final List<AchievementProgress> cached = this.entries.get(account);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        // computeIfAbsent is atomic per key, so two concurrent misses for the same account
        // share one load rather than both hitting storage. The value published is the
        // future, never the loaded list — a partially-built list would be visible.
        return this.loading.computeIfAbsent(
                account,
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
     * Returns an account's progress, mapping each record through a function.
     *
     * <p>For a caller that wants one field out of every record. Mapping is applied to the
     * snapshot, so it cannot observe a half-updated account.
     *
     * @param account the account to look up
     * @param mapper   applied to each record
     * @param <T>      the mapped type
     * @return a future completing with an immutable list
     */
    public <T> CompletableFuture<List<T>> map(
            final Account account,
            final Function<AchievementProgress, T> mapper) {

        return get(account).thenApply(records -> records.stream().map(mapper).toList());
    }

    /**
     * Replaces an account's cached records, RAM-first.
     *
     * <p>Callers update the cache before flushing so the player sees their change
     * immediately; the storage write is a separate, asynchronous step. A failure there
     * costs durability, not correctness of what the player was just shown.
     *
     * @param account the account whose records changed
     * @param records  the new records
     */
    public void put(final Account account, final List<AchievementProgress> records) {
        this.entries.put(
                Objects.requireNonNull(account, "account must not be null"),
                List.copyOf(records));
    }

    /**
     * Applies a change to an account's cached records, RAM-first.
     *
     * <p>Computed inside {@link ConcurrentHashMap#compute} so a concurrent write to the
     * same player cannot be lost — the update is applied to whatever is there at commit
     * time, not to a copy read before it.
     *
     * @param account the account whose records changed
     * @param updater  applied to the current snapshot
     * @return the new snapshot
     */
    public List<AchievementProgress> update(
            final Account account,
            final Function<List<AchievementProgress>, List<AchievementProgress>> updater) {

        return this.entries.compute(account, (id, current) -> {
            final List<AchievementProgress> base = current == null ? List.of() : current;
            return List.copyOf(updater.apply(base));
        });
    }

    /**
     * Looks up one record in an account's cached progress.
     *
     * @param account       the account to look in
     * @param achievementId the achievement to find
     * @return a future completing with the record, or empty when absent
     */
    public CompletableFuture<Optional<AchievementProgress>> get(
            final Account account,
            final String achievementId) {

        return get(account).thenApply(records -> records.stream()
                .filter(record -> record.achievementId().equals(achievementId))
                .findFirst());
    }

    /**
     * Drops an account from the cache, for example when its player disconnects.
     *
     * @param account the account to evict
     */
    public void invalidate(final Account account) {
        this.entries.remove(account);
        this.loading.remove(account);
    }

    /**
     * Returns how many accounts are currently cached.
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
