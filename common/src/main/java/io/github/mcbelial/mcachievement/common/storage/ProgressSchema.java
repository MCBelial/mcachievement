package io.github.mcbelial.mcachievement.common.storage;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The progress table: its statements, its creation, and the migration from 0.1.0.
 *
 * <p>Every identifier here is a compile-time constant; values are always bound by the
 * caller's {@link java.sql.PreparedStatement}.
 *
 * <p><strong>The 0.1.0 table</strong> was keyed by {@code (player_id, achievement_id)}.
 * {@link #prepare} finds it by its {@code player_id} column and migrates it in place: the
 * rows keep their table name and every one becomes {@code account_type = 'player'},
 * {@code account_uuid = player_id}, which is exactly the account a player resolves to
 * without MCIdentity. The migration runs in one transaction, so a failure leaves the old
 * table untouched.
 */
final class ProgressSchema {

    /** The progress table. */
    static final String TABLE = "mcachievement_progress";

    /** Where the 0.1.0 rows wait while the new table is built. */
    static final String LEGACY_TABLE = "mcachievement_progress_v010";

    /** The account type every 0.1.0 row belonged to. */
    static final String LEGACY_ACCOUNT_TYPE = "player";

    static final String CREATE = "CREATE TABLE IF NOT EXISTS " + TABLE + " ("
            + "account_type VARCHAR(50) NOT NULL, "
            + "account_uuid VARCHAR(36) NOT NULL, "
            + "achievement_id VARCHAR(128) NOT NULL, "
            + "tier INT NOT NULL, "
            + "unlocked_at BIGINT, "
            + "PRIMARY KEY (account_type, account_uuid, achievement_id))";

    static final String SELECT = "SELECT achievement_id, tier, unlocked_at FROM " + TABLE
            + " WHERE account_type = ? AND account_uuid = ?";

    static final String DELETE = "DELETE FROM " + TABLE + " WHERE account_type = ? AND account_uuid = ?";

    static final String INSERT = "INSERT INTO " + TABLE
            + " (account_type, account_uuid, achievement_id, tier, unlocked_at) VALUES (?, ?, ?, ?, ?)";

    private ProgressSchema() {
    }

    /**
     * Creates the table, migrating a 0.1.0 table first when one is there. Idempotent.
     *
     * @param connection an open connection
     * @throws SQLException if the table cannot be created or migrated
     */
    static void prepare(final Connection connection) throws SQLException {
        final Set<String> columns = columnsOf(connection, TABLE);
        if (columns.contains("player_id") && !columns.contains("account_type")) {
            migrateLegacy(connection);
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE);
        }
    }

    private static void migrateLegacy(final Connection connection) throws SQLException {
        final boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("ALTER TABLE " + TABLE + " RENAME TO " + LEGACY_TABLE);
            statement.executeUpdate(CREATE);
            statement.executeUpdate("INSERT INTO " + TABLE
                    + " (account_type, account_uuid, achievement_id, tier, unlocked_at)"
                    + " SELECT '" + LEGACY_ACCOUNT_TYPE + "', player_id, achievement_id, tier, unlocked_at"
                    + " FROM " + LEGACY_TABLE);
            statement.executeUpdate("DROP TABLE " + LEGACY_TABLE);
            connection.commit();
        } catch (final SQLException | RuntimeException failure) {
            connection.rollback();
            throw failure;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    /**
     * Lists a table's column names, lower-cased; empty when the table does not exist.
     */
    private static Set<String> columnsOf(final Connection connection, final String table) throws SQLException {
        final Set<String> columns = new HashSet<>();
        final DatabaseMetaData metaData = connection.getMetaData();
        for (final String name : new String[] {table, table.toUpperCase(Locale.ROOT)}) {
            try (ResultSet results = metaData.getColumns(null, null, name, null)) {
                while (results.next()) {
                    columns.add(results.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
            }
            if (!columns.isEmpty()) {
                break;
            }
        }
        return columns;
    }
}
