package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.AsyncExecutor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * A durable backend over any JDBC source.
 *
 * <p>Takes a {@link java.sql.Connection} rather than a driver or a URL, so this class
 * compiles and is testable against an in-memory database without the module taking a
 * dependency on a driver. Choosing SQLite, MySQL, or PostgreSQL is the caller's decision.
 *
 * <p><strong>Every statement is a {@link PreparedStatement} with its parameters bound.</strong>
 * A player UUID and an achievement id are attacker-influenced in the sense that any
 * plugin or client can supply them, so string-concatenated SQL is never acceptable here.
 * Column names are the only identifiers written into the statement text, and those are
 * compile-time constants in this file.
 *
 * <p>Every operation runs on {@link AsyncExecutor} and returns a future. A connection is
 * taken and returned per operation, so a slow query holds a pool slot rather than a
 * connection for the length of a player's session.
 */
public final class SqlAchievementStore extends AchievementStore {

    private static final String TABLE = "mcachievement_progress";
    private static final int BATCH_SIZE = 500;

    private final ConnectionSource connectionSource;

    /**
     * Supplies a connection for one operation. Implemented by the caller, which is where
     * the driver's URL and credentials live.
     */
    @FunctionalInterface
    public interface ConnectionSource {

        /**
         * Opens a connection.
         *
         * @return an open connection the caller must close
         * @throws SQLException if the connection cannot be opened
         */
        Connection open() throws SQLException;
    }

    /**
     * Creates a store over the given connection source.
     *
     * @param connectionSource supplies a connection per operation
     */
    public SqlAchievementStore(final ConnectionSource connectionSource) {
        this.connectionSource = Objects.requireNonNull(connectionSource, "connectionSource must not be null");
    }

    /**
     * Creates the progress table if it is absent.
     *
     * <p>Idempotent, so it is safe on every boot. Definitions are configuration rather
     * than player data and are deliberately not stored here — the cache is seeded from
     * configuration, which is where a server owner edits them.
     *
     * @return a future completing when the table exists
     */
    public CompletableFuture<Void> createSchema() {
        return CompletableFuture
                .supplyAsync(() -> {
                    try (Connection connection = this.connectionSource.open();
                         Statement statement = connection.createStatement()) {

                        statement.executeUpdate(
                                "CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                                        + "player_id VARCHAR(36) NOT NULL, "
                                        + "achievement_id VARCHAR(128) NOT NULL, "
                                        + "tier INT NOT NULL, "
                                        + "unlocked_at BIGINT, "
                                        + "PRIMARY KEY (player_id, achievement_id))");

                        return null;
                    } catch (final SQLException exception) {
                        throw new StorageException("Failed to create the progress table", exception);
                    }
                }, AsyncExecutor.executor());
    }

    @Override
    public CompletableFuture<List<Achievement>> loadAll() {
        // Definitions are not stored. Returning an empty list is the honest answer, and a
        // caller composes with it exactly as it would with a slow backend.
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> loadProgress(final UUID playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        final String id = playerId.toString();

        return CompletableFuture.supplyAsync(() -> {
            final String sql = "SELECT achievement_id, tier, unlocked_at FROM " + TABLE
                    + " WHERE player_id = ?";

            try (Connection connection = this.connectionSource.open();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, id);

                final List<AchievementProgress> records = new ArrayList<>();
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        final long unlockedAt = results.getLong("unlocked_at");
                        records.add(new AchievementProgress(
                                playerId,
                                results.getString("achievement_id"),
                                results.getInt("tier"),
                                results.wasNull() || unlockedAt <= 0L
                                        ? Optional.empty()
                                        : Optional.of(Instant.ofEpochMilli(unlockedAt))));
                    }
                }
                return List.copyOf(records);

            } catch (final SQLException exception) {
                throw new StorageException("Failed to load progress for " + id, exception);
            }
        }, AsyncExecutor.executor());
    }

    @Override
    public CompletableFuture<Void> saveProgress(
            final UUID playerId,
            final List<AchievementProgress> records) {

        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(records, "records must not be null");

        return CompletableFuture.runAsync(() -> {
            final String deleteSql = "DELETE FROM " + TABLE + " WHERE player_id = ?";
            final String insertSql = "INSERT INTO " + TABLE
                    + " (player_id, achievement_id, tier, unlocked_at) VALUES (?, ?, ?, ?)";

            try (Connection connection = this.connectionSource.open()) {

                // Replace wholesale rather than diffing. A player's whole record set is
                // small, and a diff would have to reason about rows this process never
                // loaded — a cache that was only partially warm would silently drop
                // progress it did not know about.
                try (PreparedStatement delete = connection.prepareStatement(deleteSql)) {
                    delete.setString(1, playerId.toString());
                    delete.executeUpdate();
                }

                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    int pending = 0;
                    for (final AchievementProgress record : records) {
                        insert.setString(1, playerId.toString());
                        insert.setString(2, requireId(record.achievementId()));
                        insert.setInt(3, requireTier(record.tier()));
                        insert.setTimestamp(4, record.unlockedAt()
                                .map(instant -> Timestamp.from(instant))
                                .orElse(null));
                        insert.addBatch();

                        if (++pending % BATCH_SIZE == 0) {
                            insert.executeBatch();
                        }
                    }
                    if (pending % BATCH_SIZE != 0) {
                        insert.executeBatch();
                    }
                }

            } catch (final SQLException exception) {
                throw new StorageException("Failed to save progress for " + playerId, exception);
            }
        }, AsyncExecutor.executor());
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.completedFuture(null);
    }
}
