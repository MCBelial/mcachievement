package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A durable backend over any JDBC source, keyed by account.
 *
 * <p>Progress rows are keyed by {@code (account_type, account_uuid, achievement_id)}, the
 * same {@code account_type} + {@code account_uuid} pair every account-keyed plugin uses, so
 * a clan's progress and a player's never share a row. Every account with progress is
 * registered in the shared {@code accounts} table, which the progress rows reference.
 *
 * <p>Takes a {@link ConnectionSource} rather than a driver or a URL, so this class compiles
 * and is testable without the module depending on a driver. Choosing SQLite, MySQL, or
 * PostgreSQL is the caller's decision.
 *
 * <p><strong>Every statement is a {@link PreparedStatement} with its parameters bound.</strong>
 * Account ids and achievement ids can come from any plugin, so string-concatenated values are
 * never acceptable here. The table and column names written into statement text are
 * compile-time constants in {@link ProgressSchema}.
 *
 * <p>Every operation runs on this store's own single-thread executor and returns a future.
 * One thread means writes are applied in the order they were asked for and a file database
 * such as SQLite never sees two writers at once.
 */
public final class SqlAchievementStore extends AchievementStore {

    private static final int BATCH_SIZE = 500;

    private final ConnectionSource connectionSource;
    private final ExecutorService executor;
    private final AtomicReference<CompletableFuture<Void>> ready = new AtomicReference<>();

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
     * Creates a store over the given connection source, with its own worker thread.
     *
     * @param connectionSource supplies a connection per operation
     */
    public SqlAchievementStore(final ConnectionSource connectionSource) {
        this.connectionSource = Objects.requireNonNull(connectionSource, "connectionSource must not be null");
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "MCAchievement-SQL");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Creates the shared accounts table and the progress table if they are absent.
     *
     * <p>Runs once; a second call returns the same future. Every other operation waits for
     * it, so a caller that never calls it still gets a prepared table.
     *
     * @return a future completing when the table is ready
     */
    @Override
    public CompletableFuture<Void> open() {
        final CompletableFuture<Void> existing = this.ready.get();
        if (existing != null) {
            return existing;
        }
        final CompletableFuture<Void> created = new CompletableFuture<>();
        if (!this.ready.compareAndSet(null, created)) {
            return this.ready.get();
        }
        CompletableFuture.runAsync(() -> {
            try (Connection connection = this.connectionSource.open()) {
                ProgressSchema.prepare(connection);
            } catch (final SQLException exception) {
                throw new StorageException("Failed to prepare the progress table", exception);
            }
        }, this.executor).whenComplete((ignored, failure) -> {
            if (failure != null) {
                created.completeExceptionally(failure);
            } else {
                created.complete(null);
            }
        });
        return created;
    }

    @Override
    public CompletableFuture<List<Achievement>> loadAll() {
        // Definitions are configuration, not player data, and are deliberately not stored.
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> loadProgress(final Account account) {
        Objects.requireNonNull(account, "account must not be null");

        return open().thenApplyAsync(ignored -> {
            try (Connection connection = this.connectionSource.open();
                 PreparedStatement statement = connection.prepareStatement(ProgressSchema.SELECT)) {

                statement.setString(1, account.type());
                statement.setString(2, account.uuid().toString());

                final List<AchievementProgress> records = new ArrayList<>();
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        final long unlockedAt = results.getLong("unlocked_at");
                        final boolean locked = results.wasNull() || unlockedAt <= 0L;
                        records.add(new AchievementProgress(
                                account,
                                results.getString("achievement_id"),
                                results.getInt("tier"),
                                locked ? Optional.empty() : Optional.of(Instant.ofEpochMilli(unlockedAt))));
                    }
                }
                return List.copyOf(records);

            } catch (final SQLException exception) {
                throw new StorageException("Failed to load progress for " + account, exception);
            }
        }, this.executor);
    }

    @Override
    public CompletableFuture<Void> saveProgress(final Account account, final List<AchievementProgress> records) {
        Objects.requireNonNull(account, "account must not be null");
        final List<AchievementProgress> snapshot =
                List.copyOf(Objects.requireNonNull(records, "records must not be null"));

        return open().thenRunAsync(() -> {
            try (Connection connection = this.connectionSource.open()) {
                final boolean autoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    replace(connection, account, snapshot);
                    connection.commit();
                } catch (final SQLException | RuntimeException failure) {
                    connection.rollback();
                    throw failure;
                } finally {
                    connection.setAutoCommit(autoCommit);
                }
            } catch (final SQLException exception) {
                throw new StorageException("Failed to save progress for " + account, exception);
            }
        }, this.executor);
    }

    /**
     * Registers the account and replaces its rows wholesale, inside the caller's transaction.
     *
     * <p>Wholesale rather than a diff: an account's record set is small, and a diff would
     * have to reason about rows this process never loaded.
     */
    private void replace(final Connection connection, final Account account, final List<AchievementProgress> records)
            throws SQLException {

        final String uuid = account.uuid().toString();
        if (!records.isEmpty()) {
            // The progress table references the shared accounts table.
            try (PreparedStatement ensure = connection.prepareStatement(ProgressSchema.ENSURE_ACCOUNT)) {
                ensure.setString(1, account.type());
                ensure.setString(2, uuid);
                ensure.executeUpdate();
            }
        }
        try (PreparedStatement delete = connection.prepareStatement(ProgressSchema.DELETE)) {
            delete.setString(1, account.type());
            delete.setString(2, uuid);
            delete.executeUpdate();
        }

        try (PreparedStatement insert = connection.prepareStatement(ProgressSchema.INSERT)) {
            int pending = 0;
            for (final AchievementProgress record : records) {
                insert.setString(1, account.type());
                insert.setString(2, uuid);
                insert.setString(3, requireId(record.achievementId()));
                insert.setInt(4, requireTier(record.tier()));
                if (record.unlockedAt().isPresent()) {
                    insert.setLong(5, record.unlockedAt().get().toEpochMilli());
                } else {
                    insert.setNull(5, Types.BIGINT);
                }
                insert.addBatch();

                if (++pending % BATCH_SIZE == 0) {
                    insert.executeBatch();
                }
            }
            if (pending % BATCH_SIZE != 0) {
                insert.executeBatch();
            }
        }
    }

    @Override
    public CompletableFuture<Void> close() {
        // Queued behind every pending write, so a shutdown never drops one.
        return CompletableFuture.runAsync(() -> { }, this.executor)
                .whenComplete((ignored, failure) -> this.executor.shutdown());
    }
}
