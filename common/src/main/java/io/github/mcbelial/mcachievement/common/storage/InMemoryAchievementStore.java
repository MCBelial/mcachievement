package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Progress in RAM, lost when the server stops. For tests and throwaway servers.
 *
 * <p>Every future it returns is already complete.
 */
public final class InMemoryAchievementStore implements AchievementStore {

    private final Map<Account, List<AchievementProgress>> progress = new ConcurrentHashMap<>();

    private final Map<String, Achievement> definitions = new ConcurrentSkipListMap<>();

    @Override
    public CompletableFuture<List<Achievement>> loadDefinitions() {
        return CompletableFuture.completedFuture(List.copyOf(this.definitions.values()));
    }

    @Override
    public CompletableFuture<Void> saveDefinition(final Achievement achievement) {
        this.definitions.put(achievement.id(), achievement);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> deleteDefinition(final String achievementId) {
        this.definitions.remove(achievementId);
        this.progress.replaceAll((account, records) -> records.stream()
                .filter(record -> !record.achievementId().equals(achievementId)).toList());
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> deleteProgress(
            final Account account,
            final String achievementId,
            final String scope) {

        this.progress.computeIfPresent(account, (id, records) -> records.stream()
                .filter(record -> !record.achievementId().equals(achievementId) || !record.scope().equals(scope))
                .toList());
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> loadProgress(final Account account) {
        return CompletableFuture.completedFuture(this.progress.getOrDefault(account, List.of()));
    }

    @Override
    public CompletableFuture<Void> saveProgress(
            final Account account,
            final List<AchievementProgress> records) {

        this.progress.put(account, List.copyOf(records));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> close() {
        this.progress.clear();
        return CompletableFuture.completedFuture(null);
    }
}
