package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The progress of an account in the scope it is in now.
 */
public final class ScopedProgress {

    private final AccountScopes scopes;
    private final AchievementCache cache;

    /**
     * @param scopes which scope an account is in
     * @param cache  the progress cache
     */
    public ScopedProgress(final AccountScopes scopes, final AchievementCache cache) {
        this.scopes = scopes;
        this.cache = cache;
    }

    /**
     * @param account the account
     * @return a future with the records of its scope, empty when the scope is not known
     */
    public CompletableFuture<List<AchievementProgress>> of(final Account account) {
        Objects.requireNonNull(account, "account must not be null");
        return this.scopes.of(account)
                .map(scope -> this.cache.get(account).thenApply(records -> records.stream()
                        .filter(record -> record.scope().equals(scope)).toList()))
                .orElseGet(() -> CompletableFuture.completedFuture(List.of()));
    }

    /**
     * @param account       the account
     * @param achievementId the achievement
     * @return a future with its record in the scope of the account
     */
    public CompletableFuture<Optional<AchievementProgress>> of(final Account account, final String achievementId) {
        return of(account).thenApply(records -> records.stream()
                .filter(record -> record.achievementId().equals(achievementId)).findFirst());
    }
}
