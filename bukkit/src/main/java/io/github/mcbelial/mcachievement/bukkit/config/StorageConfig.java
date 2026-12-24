package io.github.mcbelial.mcachievement.bukkit.config;

import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;

/**
 * Opens the backend {@code database:} in {@code config.yml} names.
 *
 * <pre>
 * database:
 *   type: sqlite        # or central, or memory
 *   sqlite:
 *     file: "mcachievement.db"
 * central_server:
 *   url: "https://server.com"
 *   token: ""
 *   timeout_seconds: 10
 * </pre>
 */
public final class StorageConfig {

    private StorageConfig() {
    }

    /**
     * Opens the configured store.
     *
     * @param root       the plugin's configuration root
     * @param dataFolder the plugin folder the SQLite file lives in
     * @return the store, not yet {@link AchievementStore#open() opened}
     * @throws IllegalArgumentException for an unknown type, a missing driver or a {@code central_server} value
     *                                  that cannot be used
     */
    public static AchievementStore open(final ConfigurationSection root, final File dataFolder) {
        final AchievementStorage.Backend backend = AchievementStorage.parse(root.getString("database.type", "sqlite"));
        if (backend == AchievementStorage.Backend.CENTRAL) {
            return AchievementStorage.openCentral(
                    root.getString("central_server.url", ""),
                    root.getString("central_server.token", ""),
                    root.getInt("central_server.timeout_seconds", 10));
        }
        final String file = root.getString("database.sqlite.file", "mcachievement.db");
        return AchievementStorage.open(backend, new File(dataFolder, file).toPath());
    }
}
