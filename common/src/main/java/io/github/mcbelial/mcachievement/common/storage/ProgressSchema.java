package io.github.mcbelial.mcachievement.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The progress table and the shared {@code accounts} table it references: their
 * statements and their creation.
 *
 * <p>Every identifier here is a compile-time constant; values are always bound by the
 * caller's {@link java.sql.PreparedStatement}.
 *
 * <p><strong>The shared table.</strong> {@code accounts} is shared with MCMultiverse,
 * MCRealm and every other plugin keyed by {@code account_type} + {@code account_uuid}. Its
 * statement is {@code schema/accounts/sqlite.sql}, byte-identical to the copy in every
 * plugin that shares it; a unit test pins its SHA-256. Whichever plugin starts first
 * creates it. The progress table's account columns use its types and reference it with a
 * composite foreign key, so an account is inserted into it before any progress is saved.
 */
final class ProgressSchema {

    /** The progress table. */
    static final String TABLE = "mcachievement_progress";

    /** The shared accounts table. */
    static final String ACCOUNTS_TABLE = "accounts";

    /** The class path resource holding the shared SQLite statement. */
    static final String ACCOUNTS_RESOURCE = "schema/accounts/sqlite.sql";

    static final String CREATE = "CREATE TABLE IF NOT EXISTS " + TABLE + " ("
            + "account_type TEXT NOT NULL, "
            + "account_uuid TEXT NOT NULL, "
            + "achievement_id VARCHAR(128) NOT NULL, "
            + "tier INT NOT NULL, "
            + "unlocked_at BIGINT, "
            + "PRIMARY KEY (account_type, account_uuid, achievement_id), "
            + "FOREIGN KEY (account_type, account_uuid) REFERENCES " + ACCOUNTS_TABLE
            + " (account_type, account_uuid))";

    static final String ENSURE_ACCOUNT = "INSERT OR IGNORE INTO " + ACCOUNTS_TABLE
            + " (account_type, account_uuid) VALUES (?, ?)";

    static final String SELECT = "SELECT achievement_id, tier, unlocked_at FROM " + TABLE
            + " WHERE account_type = ? AND account_uuid = ?";

    static final String DELETE = "DELETE FROM " + TABLE + " WHERE account_type = ? AND account_uuid = ?";

    static final String INSERT = "INSERT INTO " + TABLE
            + " (account_type, account_uuid, achievement_id, tier, unlocked_at) VALUES (?, ?, ?, ?, ?)";

    private ProgressSchema() {
    }

    /**
     * Reads the shared {@code accounts} statement exactly as stored.
     *
     * @return the raw bytes of {@code schema/accounts/sqlite.sql}
     */
    static byte[] accountsStatement() {
        try (InputStream in = ProgressSchema.class.getClassLoader().getResourceAsStream(ACCOUNTS_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + ACCOUNTS_RESOURCE);
            }
            return in.readAllBytes();
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Creates the shared accounts table and the progress table when they are missing.
     * Idempotent.
     *
     * @param connection an open connection
     * @throws SQLException if a table cannot be created
     */
    static void prepare(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(new String(accountsStatement(), StandardCharsets.UTF_8).trim());
            statement.executeUpdate(CREATE);
        }
    }
}
