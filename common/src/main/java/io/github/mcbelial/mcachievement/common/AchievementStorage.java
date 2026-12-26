package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.central.CentralAchievementStore;
import io.github.mcbelial.mcachievement.common.storage.InMemoryAchievementStore;
import io.github.mcbelial.mcachievement.common.storage.SqlAchievementStore;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * The one way into the storage layer, deliberately placed outside the
 * {@code common.storage} package.
 *
 * <p>Which backend a server uses is a deployment decision, and the modules that boot the
 * plugin are server modules. If they could name a backend directly, the storage layer would
 * stop being an internal detail: a server module could hold a connection open, choose the
 * backend for a server it does not own, or reach past {@link AchievementStore} into a
 * backend's own types, and none of that would show up as a dependency change. Selecting
 * through this factory keeps them depending on the contract alone, which is what the
 * architecture boundary test checks for.
 *
 * <p>Backends are added here as they are chosen, not speculatively: {@link Backend#SQLITE}
 * for one server, {@link Backend#CENTRAL} for a network, {@link Backend#MEMORY} for tests and
 * throwaway servers.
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
         * Progress held in RAM for the life of the server and lost on restart. For a
         * development server and for tests.
         */
        MEMORY,

        /**
         * Progress in a SQLite file in the plugin folder, keyed by
         * {@code (account_type, account_uuid, achievement_id)} and referencing the shared
         * {@code accounts} table. The default.
         *
         * <p>The driver is {@code org.xerial:sqlite-jdbc}, which MCLibs
         * provides.
         */
        SQLITE,

        /**
         * Progress on the MCEngine central server, shared by every server of a network.
         * Opened with {@link AchievementStorage#openCentral(String, String, int)}.
         */
        CENTRAL
    }

    /** The SQLite JDBC driver class. */
    private static final String SQLITE_DRIVER = "org.sqlite.JDBC";

    /**
     * Opens a backend that lives on this machine.
     *
     * <p>Opening does no I/O. The shared accounts table and the progress table are created by
     * {@link AchievementStore#open()}, which the caller starts once at enable; every
     * operation waits for it.
     *
     * @param backend    which backend to open
     * @param sqliteFile the database file, used by {@link Backend#SQLITE}
     * @return the store
     * @throws IllegalArgumentException if the backend cannot be opened, so a server fails
     *                                  at start with a clear cause rather than at the first
     *                                  player's first award
     */
    public static AchievementStore open(final Backend backend, final Path sqliteFile) {
        Objects.requireNonNull(backend, "backend must not be null");

        return switch (backend) {
            case MEMORY -> new InMemoryAchievementStore();
            case SQLITE -> openSqlite(Objects.requireNonNull(sqliteFile, "sqliteFile must not be null"));
            case CENTRAL -> throw new IllegalArgumentException("central storage is opened with openCentral");
        };
    }

    /**
     * Opens {@link Backend#CENTRAL}. Opening does no I/O.
     *
     * @param url            the base URL of the central server
     * @param token          an issued key of the server, or its master key
     * @param timeoutSeconds how long to wait for an answer, 1 or more
     * @return the store
     * @throws IllegalArgumentException if a value cannot be used
     */
    public static AchievementStore openCentral(final String url, final String token, final int timeoutSeconds) {
        return new CentralAchievementStore(url, token, timeoutSeconds);
    }

    private static AchievementStore openSqlite(final Path file) {
        try {
            // Registering the driver through this plugin's class loader is what lets
            // DriverManager hand it out: the server loads plugin libraries in a loader
            // DriverManager's own service lookup never sees.
            Class.forName(SQLITE_DRIVER, true, AchievementStorage.class.getClassLoader());
        } catch (final ClassNotFoundException missing) {
            throw new IllegalArgumentException("SQLite storage needs " + SQLITE_DRIVER
                    + "; MCLibs 0.8.0 or newer provides it", missing);
        }
        // SQLite creates the file, but not the folder it is in.
        file.toAbsolutePath().getParent().toFile().mkdirs();
        final String url = "jdbc:sqlite:" + file.toAbsolutePath();
        // SQLite checks the progress table's foreign key only on connections that ask.
        final Properties properties = new Properties();
        properties.setProperty("foreign_keys", "true");
        return new SqlAchievementStore(() -> DriverManager.getConnection(url, properties));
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

        try {
            return Backend.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (final IllegalArgumentException unknown) {
            throw new IllegalArgumentException("unknown storage backend '" + name + "'; expected one of: "
                    + Arrays.stream(Backend.values()).map(backend -> backend.name().toLowerCase(Locale.ROOT))
                            .collect(Collectors.joining(", ")));
        }
    }
}
