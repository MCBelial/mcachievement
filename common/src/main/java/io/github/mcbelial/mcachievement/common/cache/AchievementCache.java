package io.github.mcbelial.mcachievement.common.cache;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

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
    /** What was handed to the store and is not confirmed yet, by account. */
    private final Map<Account, List<AchievementProgress>> unsaved = new ConcurrentHashMap<>();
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

        // Two misses for one account share one load. What is published is the future, never
        // the loaded list, and it is published before the load starts: a store may answer at
        // once, on this thread.
        final CompletableFuture<List<AchievementProgress>> load = new CompletableFuture<>();
        final CompletableFuture<List<AchievementProgress>> running = this.loading.putIfAbsent(account, load);
        if (running != null) {
            return running;
        }
        this.store.loadProgress(account).whenComplete((records, failure) -> {
            if (failure != null) {
                this.loading.remove(account, load);
                load.completeExceptionally(failure);
                return;
            }
            final List<AchievementProgress> loaded = List.copyOf(records);
            // Whatever is cached by now is newer than what was read.
            final List<AchievementProgress> newer = this.entries.putIfAbsent(account, loaded);
            this.loading.remove(account, load);
            load.complete(newer == null ? loaded : newer);
        });
        return load;
    }

    /**
     * Changes an account's records, in the cache first and then in the store.
     *
     * <p>The change is decided, applied and handed to the store as one step per account, so
     * two changes at the same moment see each other and are saved in the order they were made.
     * A failed save costs durability, not correctness of what the player was just shown.
     *
     * @param account the account to change
     * @param change  gets the current snapshot; returns the new one, or the same instance to
     *                change nothing
     * @return a future completing with whether anything changed, once it is saved
     */
    public CompletableFuture<Boolean> update(
            final Account account,
            final UnaryOperator<List<AchievementProgress>> change) {

        return get(account).thenCompose(ignored -> {
            final AtomicReference<CompletableFuture<Boolean>> saved = new AtomicReference<>();
            this.entries.computeIfPresent(account, (id, current) -> {
                final List<AchievementProgress> updated = change.apply(current);
                if (updated == current) {
                    saved.set(CompletableFuture.completedFuture(false));
                    return current;
                }
                final List<AchievementProgress> snapshot = List.copyOf(updated);
                saved.set(save(id, snapshot).thenApply(done -> true));
                return snapshot;
            });
            // Null when the account left the cache since the load: load it again, because
            // changing an empty list would erase what is stored.
            return saved.get() == null ? update(account, change) : saved.get();
        });
    }

    /**
     * Saves an account's cached records again when their last save failed or is still running.
     *
     * <p>Records the store already has are not written: another server may have changed them
     * there since, and a save replaces them all.
     *
     * @param account the account to save
     * @return a future completing when the write is durable, at once when nothing is unsaved
     */
    public CompletableFuture<Void> flush(final Account account) {
        final AtomicReference<CompletableFuture<Void>> saved =
                new AtomicReference<>(CompletableFuture.completedFuture(null));
        this.entries.computeIfPresent(account, (id, current) -> {
            if (this.unsaved.containsKey(id)) {
                saved.set(save(id, current));
            }
            return current;
        });
        return saved.get();
    }

    private CompletableFuture<Void> save(final Account account, final List<AchievementProgress> records) {
        this.unsaved.put(account, records);
        return this.store.saveProgress(account, records)
                .thenRun(() -> this.unsaved.remove(account, records));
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

        Objects.requireNonNull(achievementId, "achievementId must not be null");
        return get(account).thenApply(records -> records.stream()
                .filter(record -> record.achievementId().equals(achievementId))
                .findFirst());
    }

    /**
     * Saves an account's unsaved records, then drops it. It stays cached when the save fails.
     *
     * @param account the account to unload
     * @return a future completing when the write is durable
     */
    public CompletableFuture<Void> unload(final Account account) {
        return flush(account).thenRun(() -> invalidate(account));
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
}
