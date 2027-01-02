package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * What an account has unlocked, and the score that makes.
 */
public final class UnlockedAchievements {

    private final CachedAchievementRegistry definitions;
    private final ScopedProgress progress;

    /**
     * @param definitions the loaded achievements
     * @param progress    progress in the current scope
     */
    public UnlockedAchievements(final CachedAchievementRegistry definitions, final ScopedProgress progress) {
        this.definitions = Objects.requireNonNull(definitions, "definitions must not be null");
        this.progress = Objects.requireNonNull(progress, "progress must not be null");
    }

    /**
     * @param account the account
     * @return a future with the ids it unlocked
     */
    public CompletableFuture<Set<String>> idsOf(final Account account) {
        return this.progress.of(account).thenApply(records -> records.stream()
                .filter(AchievementProgress::isUnlocked)
                .map(AchievementProgress::achievementId)
                .collect(Collectors.toUnmodifiableSet()));
    }

    /**
     * @param account the account
     * @return a future with its total score
     */
    public CompletableFuture<Integer> scoreOf(final Account account) {
        return idsOf(account).thenApply(this.definitions::scoreOf);
    }
}
