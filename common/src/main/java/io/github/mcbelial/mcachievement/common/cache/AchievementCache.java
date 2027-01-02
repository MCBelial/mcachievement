package io.github.mcbelial.mcachievement.common.cache;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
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
    private final Map<Account, Unsaved> unsaved = new ConcurrentHashMap<>();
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
            this.loading.computeIfPresent(account, (id, current) -> {
                if (current != load) {
                    return current;
                }
                // Not for a load the account was dropped during: it could be old by now.
                this.entries.putIfAbsent(id, loaded);
                return null;
            });
            // An award made meanwhile is newer than what was read.
            load.complete(this.entries.getOrDefault(account, loaded));
        });
        return load;
    }

    /**
     * Changes an account's records, in the cache first and then in the store.
     *
     * <p>The change is decided, applied and handed to the store as one step per account, so
     * two changes at the same moment see each other and are saved in the order they were made.
     * A failed save costs durability, not correctness of what the player was just shown, and
     * the same change made again saves it again.
     *
     * @param account the account to change
     * @param change  gets the current snapshot; returns the new one, or the same instance to
     *                change nothing
     * @return a future completing with whether the change is new to the store, once it is saved
     */
    public CompletableFuture<Boolean> update(
            final Account account,
            final UnaryOperator<List<AchievementProgress>> change) {

        return get(account).thenCompose(ignored -> {
            final AtomicReference<CompletableFuture<Boolean>> saved = new AtomicReference<>();
            this.entries.computeIfPresent(account, (id, current) -> {
                final List<AchievementProgress> updated = change.apply(current);
                final Unsaved pending = this.unsaved.get(id);
                final List<AchievementProgress> stored = pending == null ? current : pending.stored();
                if (updated == current) {
                    final boolean retry = pending != null && pending.failed() && change.apply(stored) != stored;
                    saved.set(retry ? save(id, current, stored).thenApply(done -> true)
                            : CompletableFuture.completedFuture(false));
                    return current;
                }
                final List<AchievementProgress> snapshot = List.copyOf(updated);
                saved.set(save(id, snapshot, stored).thenApply(done -> true));
                return snapshot;
            });
            // Null when the account left the cache since the load: load it again, because
            // changing an empty list would erase what is stored.
            return saved.get() == null ? update(account, change) : saved.get();
        });
    }

    /**
     * Changes an account's records in memory only. {@link #flush(Account)} writes them, so a
     * counter that moves on every kill does not write on every kill.
     *
     * @param account the account to change
     * @param change  gets the current snapshot; returns the new one, or the same instance to
     *                change nothing
     * @return a future completing once memory has the change
     */
    public CompletableFuture<Void> hold(
            final Account account,
            final UnaryOperator<List<AchievementProgress>> change) {

        return get(account).thenCompose(ignored -> {
            final boolean[] cached = new boolean[1];
            this.entries.computeIfPresent(account, (id, current) -> {
                cached[0] = true;
                final List<AchievementProgress> updated = change.apply(current);
                if (updated == current) {
                    return current;
                }
                final List<AchievementProgress> snapshot = List.copyOf(updated);
                final Unsaved pending = this.unsaved.get(id);
                this.unsaved.put(id, new Unsaved(snapshot, pending == null ? current : pending.stored(), true));
                return snapshot;
            });
            return cached[0] ? CompletableFuture.completedFuture(null) : hold(account, change);
        });
    }

    /**
     * Saves every account the store does not have yet.
     *
     * @return a future completing when they are durable
     */
    public CompletableFuture<Void> flushAll() {
        return CompletableFuture.allOf(this.unsaved.keySet().stream().map(this::flush)
                .toArray(CompletableFuture[]::new));
    }

    /**
     * Drops records from every account in memory without writing, because the store deletes them.
     *
     * @param dropped which records
     */
    public void forget(final Predicate<AchievementProgress> dropped) {
        this.entries.keySet().forEach(account -> forget(account, dropped));
    }

    /**
     * Drops records of one account from memory without writing.
     *
     * @param account the account
     * @param dropped which records
     */
    public void forget(final Account account, final Predicate<AchievementProgress> dropped) {
        this.entries.computeIfPresent(account, (id, current) -> {
            if (current.stream().noneMatch(dropped)) {
                return current;
            }
            final List<AchievementProgress> kept = current.stream().filter(dropped.negate()).toList();
            this.unsaved.computeIfPresent(id, (key, pending) ->
                    new Unsaved(kept, pending.stored().stream().filter(dropped.negate()).toList(), true));
            return kept;
        });
    }

    /**
     * Saves an account's cached records again when their last save failed or is still running.
     *
     * @param account the account to save
     * @return a future completing when the write is durable, at once when nothing is unsaved
     */
    public CompletableFuture<Void> flush(final Account account) {
        final AtomicReference<CompletableFuture<Void>> saved =
                new AtomicReference<>(CompletableFuture.completedFuture(null));
        this.entries.computeIfPresent(account, (id, current) -> {
            final Unsaved pending = this.unsaved.get(id);
            if (pending != null) {
                saved.set(save(id, current, pending.stored()));
            }
            return current;
        });
        return saved.get();
    }

    private CompletableFuture<Void> save(
            final Account account,
            final List<AchievementProgress> records,
            final List<AchievementProgress> stored) {

        this.unsaved.put(account, new Unsaved(records, stored, false));
        return this.store.saveProgress(account, records).whenComplete((done, failure) ->
                this.unsaved.computeIfPresent(account, (id, latest) -> latest.after(records, failure == null)));
    }

    /**
     * Saves an account's unsaved records, then drops it. It stays cached while the store does
     * not have all of them.
     *
     * @param account the account to unload
     * @return a future completing when the write is durable
     */
    public CompletableFuture<Void> unload(final Account account) {
        return flush(account).thenRun(() -> {
            // The load first: once it is gone, it can no longer fill the entry.
            this.loading.remove(account);
            this.entries.computeIfPresent(account, (id, current) -> this.unsaved.containsKey(id) ? current : null);
        });
    }

    /**
     * @param records the newest records handed to the store
     * @param stored  the records the store is known to have
     * @param failed  whether the write of the newest records failed
     */
    private record Unsaved(List<AchievementProgress> records, List<AchievementProgress> stored, boolean failed) {

        /** What is unsaved after a write ended, or null when nothing is. */
        private Unsaved after(final List<AchievementProgress> written, final boolean success) {
            if (this.records == written) {
                return success ? null : new Unsaved(this.records, this.stored, true);
            }
            return success ? new Unsaved(this.records, written, this.failed) : this;
        }
    }
}
