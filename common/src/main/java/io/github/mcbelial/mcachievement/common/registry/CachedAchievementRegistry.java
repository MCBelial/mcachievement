package io.github.mcbelial.mcachievement.common.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the loaded achievement definitions and answers reads from memory.
 *
 * <p>Definitions are small, fixed for the life of a server, and read constantly — once per
 * rendered menu item and once per score calculation. Loading them from storage on each
 * read would be the single most expensive thing this plugin does, so they are loaded once
 * and then served from a {@link Map} that is only ever replaced wholesale, never mutated.
 *
 * <p>Concurrent because Folia renders menus on region threads. Reads see either the
 * previous set or the new one and never a half-built map.
 */
public final class CachedAchievementRegistry implements AchievementRegistry {

    private final AtomicReference<Map<String, Achievement>> definitions = new AtomicReference<>(Map.of());
    private final AtomicReference<Map<AchievementCategory, List<Achievement>>> byCategory =
            new AtomicReference<>(Map.of());
    private final CompletableFuture<List<Achievement>> loaded;
    private final AtomicBoolean loadStarted = new AtomicBoolean();
    private final Loader loader;

    /**
     * Supplies the definitions to load.
     */
    @FunctionalInterface
    public interface Loader {

        /**
         * Loads every definition.
         *
         * @return a future completing with the definitions
         */
        CompletableFuture<List<Achievement>> load();
    }

    /**
     * Creates a registry that loads through the given loader on first use.
     *
     * @param loader supplies the definitions
     */
    public CachedAchievementRegistry(final Loader loader) {
        this.loader = Objects.requireNonNull(loader, "loader must not be null");
        this.loaded = new CompletableFuture<>();
    }

    /**
     * Creates a registry holding the given definitions immediately.
     *
     * @param achievements the definitions to hold
     */
    public CachedAchievementRegistry(final List<Achievement> achievements) {
        this.loader = () -> CompletableFuture.completedFuture(achievements);
        this.loaded = CompletableFuture.completedFuture(List.copyOf(achievements));
        this.loadStarted.set(true);
        replace(List.copyOf(achievements));
    }

    @Override
    public CompletableFuture<List<Achievement>> load() {
        // A server with thousands of region threads can ask at once; the CAS makes exactly
        // one of them actually load.
        if (this.loadStarted.compareAndSet(false, true)) {
            this.loader.load()
                    .whenComplete((loaded, failure) -> {
                        if (failure != null) {
                            this.loaded.completeExceptionally(failure);
                        } else {
                            replace(loaded);
                            this.loaded.complete(List.copyOf(loaded));
                        }
                    });
        }
        return this.loaded;
    }

    @Override
    public List<Achievement> all() {
        return List.copyOf(this.definitions.get().values());
    }

    @Override
    public Optional<Achievement> find(final String achievementId) {
        return achievementId == null
                ? Optional.empty()
                : Optional.ofNullable(this.definitions.get().get(achievementId));
    }

    @Override
    public List<Achievement> byCategory(final AchievementCategory category) {
        if (category == null) {
            return List.of();
        }
        return this.byCategory.get().getOrDefault(category, List.of());
    }

    @Override
    public int scoreOf(final Iterable<String> unlockedAchievementIds) {
        final Map<String, Achievement> current = this.definitions.get();
        int total = 0;
        for (final String id : unlockedAchievementIds) {
            final Achievement achievement = current.get(id);
            if (achievement != null) {
                total += achievement.points();
            }
        }
        return total;
    }

    /**
     * Replaces the loaded definitions and the per-category index derived from them.
     *
     * <p>Both maps are built first and published together, so a reader never sees a
     * definition index that disagrees with the category index.
     *
     * @param achievements the definitions to hold
     */
    public void replace(final List<Achievement> achievements) {
        final Map<AchievementCategory, List<Achievement>> grouped = new LinkedHashMap<>();
        final Map<String, Achievement> byId = new LinkedHashMap<>();

        for (final Achievement achievement : achievements) {
            byId.put(achievement.id(), achievement);
            grouped.compute(achievement.category(), (category, existing) -> {
                final List<Achievement> updated = existing == null
                        ? new ArrayList<>()
                        : new ArrayList<>(existing);
                updated.add(achievement);
                return List.copyOf(updated);
            });
        }

        this.byCategory.set(Map.copyOf(grouped));
        // Unmodifiable rather than Map.copyOf, which would lose the configuration order.
        this.definitions.set(Collections.unmodifiableMap(byId));
    }
}
