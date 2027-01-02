package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import io.github.mcengine.mclibs.api.account.Account;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlAchievementStoreTest {

    @TempDir
    Path folder;

    private String url() {
        return "jdbc:sqlite:" + this.folder.resolve("test.db").toAbsolutePath();
    }

    @Test
    void createsTheFolderOfTheFile() {
        final Path file = this.folder.resolve("plugins/MCAchievement/mcachievement.db");
        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, file);
        store.open().join();
        store.close().join();
        assertTrue(file.toFile().isFile());
    }

    @Test
    void savesAndLoadsByAccount() {
        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
        final UUID uuid = UUID.randomUUID();
        final Account player = Account.player(uuid);
        final Account clan = new Account("clan", uuid);
        final Instant when = Instant.ofEpochMilli(1_700_000_000_000L);

        store.open().join();
        store.saveProgress(player, List.of(AchievementProgress.locked(player, "first_steps", "").unlockedAt(1, when),
                AchievementProgress.locked(player, "explorer", ""))).join();

        final List<AchievementProgress> loaded = store.loadProgress(player).join();
        assertEquals(2, loaded.size());
        final AchievementProgress first = loaded.stream()
                .filter(record -> record.achievementId().equals("first_steps")).findFirst().orElseThrow();
        assertEquals(Optional.of(when), first.unlockedAt());
        assertEquals(player, first.account());

        // The same UUID under another account type is another account.
        assertTrue(store.loadProgress(clan).join().isEmpty());
        store.close().join();
    }

    @Test
    void registersEveryAccountOnceInTheSharedTable() throws Exception {
        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
        final Account player = Account.player(UUID.randomUUID());
        final Account empty = Account.player(UUID.randomUUID());

        store.saveProgress(player, List.of(AchievementProgress.locked(player, "explorer", ""))).join();
        store.saveProgress(player, List.of(AchievementProgress.locked(player, "first_steps", ""))).join();
        store.saveProgress(empty, List.of()).join();
        store.close().join();

        assertEquals(1, accountRows(player));
        assertEquals(0, accountRows(empty), "an empty save references no account");
    }

    @Test
    void aFailedStartIsTriedAgain() {
        final AtomicInteger opened = new AtomicInteger();
        final SqlAchievementStore store = new SqlAchievementStore(() -> {
            if (opened.incrementAndGet() == 1) {
                throw new SQLException("database is locked");
            }
            return DriverManager.getConnection(url());
        });

        assertThrows(CompletionException.class, () -> store.open().join());

        assertTrue(store.loadProgress(Account.player(UUID.randomUUID())).join().isEmpty());
        store.close().join();
    }

    @Test
    void progressCannotReferenceAnUnregisteredAccount() throws Exception {
        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
        store.open().join();
        store.close().join();

        final String insert = "INSERT INTO mcachievement_progress (account_type, account_uuid, achievement_id, scope, amount) "
                + "VALUES ('player', '" + UUID.randomUUID() + "', 'explorer', '', 0)";
        try (Connection connection = DriverManager.getConnection(url());
             Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            assertThrows(SQLException.class, () -> statement.executeUpdate(insert));
        }
    }

    private int accountRows(final Account account) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url());
             PreparedStatement select = connection.prepareStatement(
                     "SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?")) {
            select.setString(1, account.type());
            select.setString(2, account.uuid().toString());
            try (ResultSet results = select.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }
}
