package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Takes progress back: the unlock and the count, in the scope the account is in.
 */
public final class AchievementRevocation {

    private final AchievementStore store;
    private final AchievementCache cache;
    private final AccountScopes scopes;

    /**
     * @param store  the storage
     * @param cache  the progress cache
     * @param scopes which scope an account is in
     */
    public AchievementRevocation(final AchievementStore store, final AchievementCache cache, final AccountScopes scopes) {
        this.store = store;
        this.cache = cache;
        this.scopes = scopes;
    }

    /**
     * @param account       the account
     * @param achievementId the achievement
     * @return a future with whether there was progress to take back
     */
    public CompletableFuture<Boolean> revoke(final Account account, final String achievementId) {
        final Optional<String> scope = this.scopes.of(account);
        if (scope.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        final Predicate<AchievementProgress> revoked = record -> record.achievementId().equals(achievementId)
                && record.scope().equals(scope.get());
        return this.cache.get(account).thenCompose(records -> {
            if (records.stream().noneMatch(revoked)) {
                return CompletableFuture.completedFuture(false);
            }
            this.cache.forget(account, revoked);
            return this.store.deleteProgress(account, achievementId, scope.get()).thenApply(done -> true);
        });
    }
}
