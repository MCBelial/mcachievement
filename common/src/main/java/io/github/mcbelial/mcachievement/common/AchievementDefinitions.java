package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;

import java.util.concurrent.CompletableFuture;

/**
 * Changes definitions: in the store first, then in memory.
 */
public final class AchievementDefinitions {

    private final AchievementStore store;
    private final CachedAchievementRegistry registry;
    private final AchievementCache cache;

    /**
     * @param store    the storage
     * @param registry the definitions in memory
     * @param cache    the progress cache
     */
    public AchievementDefinitions(
            final AchievementStore store,
            final CachedAchievementRegistry registry,
            final AchievementCache cache) {

        this.store = store;
        this.registry = registry;
        this.cache = cache;
    }

    /** @return a future completing once memory has what the storage has */
    public CompletableFuture<Void> reload() {
        return this.store.loadDefinitions().thenAccept(this.registry::replaceAll);
    }

    /**
     * @param achievement a new definition, or a new version of one
     * @return a future completing once it is saved and live
     */
    public CompletableFuture<Void> save(final Achievement achievement) {
        return this.store.saveDefinition(achievement).thenRun(() -> this.registry.put(achievement));
    }

    /**
     * @param achievementId the id
     * @return a future with whether there was such an achievement
     */
    public CompletableFuture<Boolean> delete(final String achievementId) {
        if (this.registry.find(achievementId).isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        // Out of memory first, so nothing counts into rows that are being deleted.
        this.registry.remove(achievementId);
        this.cache.forget(record -> record.achievementId().equals(achievementId));
        return this.store.deleteDefinition(achievementId).thenApply(done -> true);
    }
}
