package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.storage.InMemoryAchievementStore;

import java.util.Objects;

/**
 * The one way into the storage layer, deliberately placed outside the
 * {@code common.storage} package.
 *
 * <p>Which backend a server uses is a deployment decision, and the modules that boot the
 * plugin — the engine, and any future add-on — are platform modules. If they could name a
 * backend directly, the storage layer would stop being an internal detail: a platform
 * module could hold a connection open, choose the backend for a server it does not own, or
 * reach past {@link AchievementStore} into a backend's own types, and none of that would
 * show up as a dependency change. Selecting through this factory keeps them depending on
 * the contract alone, which is what the architecture boundary test checks for.
 *
 * <p>Backends are added here as they are chosen, not speculatively. {@link Backend#MEMORY}
 * is the only one, because it is the only one implemented: {@code SqlAchievementStore} is
 * written and compiles, but which SQL dialect and driver a server runs is a decision that
 * has not been made, and shipping the constant before that would advertise a choice nobody
 * has made.
 */
public final class AchievementStorage {

    private AchievementStorage() {
        throw new UnsupportedOperationException("AchievementStorage is a factory and is never constructed");
    }

    /**
     * The storage backends a server can run on.
     */
    public enum Backend {

        /**
         * Progress held in RAM for the life of the server and lost on restart.
         *
         * <p>The default until a durable backend is chosen. Correct for a development
         * server and for a test; not something to point a live server at.
         */
        MEMORY
    }

    /**
     * Opens a backend.
     *
     * @param backend which backend to open
     * @return the store, ready to use
     * @throws IllegalArgumentException if the backend cannot be opened, so a server fails
     *                                  at start with a clear cause rather than at the first
     *                                  player's first award
     */
    public static AchievementStore open(final Backend backend) {
        Objects.requireNonNull(backend, "backend must not be null");

        return switch (backend) {
            case MEMORY -> new InMemoryAchievementStore();
        };
    }

    /**
     * Parses a backend name from configuration.
     *
     * <p>Accepts any capitalisation, because a value typed into a config file by a server
     * owner is not a place to be strict about case, and reports the legal values in the
     * failure so the fix is obvious.
     *
     * @param name the configured name
     * @return the matching backend
     * @throws IllegalArgumentException if the name matches no backend
     */
    public static Backend parse(final String name) {
        Objects.requireNonNull(name, "name must not be null");

        for (final Backend candidate : Backend.values()) {
            if (candidate.name().equalsIgnoreCase(name)) {
                return candidate;
            }
        }

        final StringBuilder legal = new StringBuilder();
        for (final Backend candidate : Backend.values()) {
            if (legal.length() > 0) {
                legal.append(", ");
            }
            legal.append(candidate.name().toLowerCase());
        }

        throw new IllegalArgumentException(
                "unknown storage backend '" + name + "'; expected one of: " + legal);
    }
}
