package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Progress in RAM, lost when the server stops. For tests and throwaway servers.
 *
 * <p>Every future it returns is already complete.
 */
public final class InMemoryAchievementStore implements AchievementStore {

    private final Map<Account, List<AchievementProgress>> progress = new ConcurrentHashMap<>();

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
