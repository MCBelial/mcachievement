package io.github.mcbelial.mcachievement.api.storage;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The storage contract every backend implements.
 *
 * <p>Deliberately an abstract class rather than an interface, so a backend can share the
 * validation every implementation needs — an id is never blank, a tier is never negative
 * — instead of each one re-deriving it. The shared behaviour is pure and synchronous; it
 * touches no I/O and no platform type, which is what keeps this module free of anything
 * that could act on its own.
 *
 * <p><strong>Every method returns a {@link CompletableFuture}.</strong> An implementation
 * must complete asynchronously, and a caller must never be tempted to wait on the result
 * from a game thread. Implementations that block a caller to do so have broken the
 * contract, not merely implemented it slowly.
 */
public abstract class AchievementStore {

    /**
     * Prepares the backend: creates its tables and migrates older ones. Called once at
     * enable; every other operation waits for it, so a caller never has to.
     *
     * <p>The default does nothing, for a backend with nothing to prepare.
     *
     * @return a future completing when the backend is ready, or exceptionally when it
     *         cannot be
     */
    public CompletableFuture<Void> open() {
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Returns every known achievement definition.
     *
     * @return a future completing with an immutable list, never {@code null}
     */
    public abstract CompletableFuture<List<Achievement>> loadAll();

    /**
     * Returns every stored progress record for one account.
     *
     * @param account the account to load
     * @return a future completing with an immutable list, never {@code null}
     */
    public abstract CompletableFuture<List<AchievementProgress>> loadProgress(Account account);

    /**
     * Writes progress for one account, replacing what is stored for it.
     *
     * @param account  the account to write
     * @param progress the records to persist
     * @return a future completing when the write is durable
     */
    public abstract CompletableFuture<Void> saveProgress(Account account, List<AchievementProgress> progress);

    /**
     * Releases the backend's resources. Called once at shutdown, off the game thread.
     *
     * @return a future completing when the backend is closed
     */
    public abstract CompletableFuture<Void> close();

    /**
     * Rejects a blank identifier before it reaches a backend.
     *
     * @param achievementId the identifier to check
     * @return the identifier, unchanged
     * @throws IllegalArgumentException if it is {@code null} or blank
     */
    protected String requireId(final String achievementId) {
        if (achievementId == null || achievementId.isBlank()) {
            throw new IllegalArgumentException("achievementId must not be null or blank");
        }
        return achievementId;
    }

    /**
     * Rejects a negative tier before it reaches a backend.
     *
     * @param tier the tier to check
     * @return the tier, unchanged
     * @throws IllegalArgumentException if it is negative
     */
    protected int requireTier(final int tier) {
        if (tier < 0) {
            throw new IllegalArgumentException("tier must not be negative: " + tier);
        }
        return tier;
    }
}
