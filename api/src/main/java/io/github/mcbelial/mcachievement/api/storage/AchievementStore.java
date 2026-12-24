package io.github.mcbelial.mcachievement.api.storage;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The storage contract every backend implements.
 *
 * <p><strong>Every method returns a {@link CompletableFuture}.</strong> An implementation
 * must complete asynchronously, and a caller must never be tempted to wait on the result
 * from a game thread. Implementations that block a caller to do so have broken the
 * contract, not merely implemented it slowly.
 */
public interface AchievementStore {

    /**
     * Prepares the backend: creates its tables. Called once at enable; every other
     * operation waits for it, so a caller never has to.
     *
     * <p>The default does nothing, for a backend with nothing to prepare.
     *
     * @return a future completing when the backend is ready, or exceptionally when it
     *         cannot be
     */
    default CompletableFuture<Void> open() {
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Returns every stored progress record for one account.
     *
     * @param account the account to load
     * @return a future completing with an immutable list, never {@code null}
     */
    CompletableFuture<List<AchievementProgress>> loadProgress(Account account);

    /**
     * Writes progress for one account. A store that several servers share keeps the records that
     * are not named, and keeps an unlock it already has.
     *
     * @param account  the account to write
     * @param progress the records to persist
     * @return a future completing when the write is durable
     */
    CompletableFuture<Void> saveProgress(Account account, List<AchievementProgress> progress);

    /**
     * Releases the backend's resources. Called once at shutdown, after the pending writes.
     *
     * @return a future completing when the backend is closed
     */
    CompletableFuture<Void> close();
}
