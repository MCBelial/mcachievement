package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The progress table: its statements, and its creation beside the shared {@code accounts}
 * table it references.
 *
 * <p>Every identifier here is a compile-time constant; values are always bound by the
 * caller's {@link java.sql.PreparedStatement}.
 *
 * <p>{@code accounts} is shared with every plugin keyed by {@code account_type} +
 * {@code account_uuid}. MCLibs holds its layout, and whichever plugin starts first creates it.
 * An account is inserted into it before any progress is saved.
 */
final class ProgressSchema {

    /** The progress table. */
    static final String TABLE = "mcachievement_progress";

    static final String CREATE = "CREATE TABLE IF NOT EXISTS " + TABLE + " ("
            + "account_type TEXT NOT NULL, "
            + "account_uuid TEXT NOT NULL, "
            + "achievement_id VARCHAR(64) NOT NULL, "
            + "scope VARCHAR(36) NOT NULL, "
            + "amount INT NOT NULL, "
            + "unlocked_at BIGINT, "
            + "PRIMARY KEY (account_type, account_uuid, achievement_id, scope), "
            + SharedAccounts.FOREIGN_KEY + ")";

    static final String SELECT = "SELECT achievement_id, scope, amount, unlocked_at FROM " + TABLE
            + " WHERE account_type = ? AND account_uuid = ?";

    static final String DELETE = "DELETE FROM " + TABLE + " WHERE account_type = ? AND account_uuid = ?";

    static final String DELETE_ONE = DELETE + " AND achievement_id = ? AND scope = ?";

    static final String DELETE_ACHIEVEMENT = "DELETE FROM " + TABLE + " WHERE achievement_id = ?";

    static final String INSERT = "INSERT INTO " + TABLE
            + " (account_type, account_uuid, achievement_id, scope, amount, unlocked_at) VALUES (?, ?, ?, ?, ?, ?)";

    /** The definitions table. */
    static final String DEFINITIONS = "mcachievement_definitions";

    static final String CREATE_DEFINITIONS = "CREATE TABLE IF NOT EXISTS " + DEFINITIONS + " ("
            + "id VARCHAR(64) NOT NULL PRIMARY KEY, "
            + "definition TEXT NOT NULL)";

    static final String SELECT_DEFINITIONS = "SELECT id, definition FROM " + DEFINITIONS + " ORDER BY id";

    static final String SAVE_DEFINITION = "INSERT INTO " + DEFINITIONS + " (id, definition) VALUES (?, ?) "
            + "ON CONFLICT(id) DO UPDATE SET definition = excluded.definition";

    static final String DELETE_DEFINITION = "DELETE FROM " + DEFINITIONS + " WHERE id = ?";

    private ProgressSchema() {
    }

    /**
     * Creates the shared accounts table and the progress table when they are missing.
     * Idempotent.
     *
     * @param connection an open connection
     * @throws SQLException if a table cannot be created
     */
    static void prepare(final Connection connection) throws SQLException {
        SharedAccounts.SQLITE.createTable(connection);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE);
            statement.executeUpdate(CREATE_DEFINITIONS);
        }
    }
}
