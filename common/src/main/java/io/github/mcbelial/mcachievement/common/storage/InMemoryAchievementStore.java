package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The default backend: everything lives in RAM for the lifetime of the server.
 *
 * <p>Worth having whether or not a real database is ever configured. The achievement
 * definitions are almost always identical on every server, and progress that has already
 * been paid out does not need a round trip to confirm — so the plugin reads this store on
 * a cold boot, and a durable backend takes over from there.
 *
 * <p>Every operation returns an already-completed future rather than blocking, so this
 * backend is a drop-in for a slow one: a caller composes identically either way.
 */
public final class InMemoryAchievementStore extends AchievementStore {

    private final Map<String, Achievement> definitions = new ConcurrentHashMap<>();
    private final Map<Account, List<AchievementProgress>> progress = new ConcurrentHashMap<>();

    /** Creates an empty store. */
    public InMemoryAchievementStore() {
    }

    /**
     * Creates a store pre-populated with definitions.
     *
     * @param achievements the definitions to load
     */
    public InMemoryAchievementStore(final List<Achievement> achievements) {
        achievements.forEach(achievement -> this.definitions.put(achievement.id(), achievement));
    }

    @Override
    public CompletableFuture<List<Achievement>> loadAll() {
        return CompletableFuture.completedFuture(List.copyOf(this.definitions.values()));
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> loadProgress(final Account account) {
        return CompletableFuture.completedFuture(snapshot(account));
    }

    @Override
    public CompletableFuture<Void> saveProgress(
            final Account account,
            final List<AchievementProgress> records) {

        this.progress.put(
                Objects.requireNonNull(account, "account must not be null"),
                List.copyOf(records));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> close() {
        this.definitions.clear();
        this.progress.clear();
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Replaces the stored definitions.
     *
     * @param achievements the definitions to hold
     */
    public void setDefinitions(final List<Achievement> achievements) {
        this.definitions.clear();
        achievements.forEach(achievement -> this.definitions.put(achievement.id(), achievement));
    }

    /**
     * Returns a stored definition.
     *
     * @param achievementId the identifier to find
     * @return the definition, or empty when unknown
     */
    public Optional<Achievement> definition(final String achievementId) {
        return Optional.ofNullable(this.definitions.get(requireId(achievementId)));
    }

    private List<AchievementProgress> snapshot(final Account account) {
        final List<AchievementProgress> stored = this.progress.get(account);
        return stored == null ? List.of() : List.copyOf(stored);
    }
}
