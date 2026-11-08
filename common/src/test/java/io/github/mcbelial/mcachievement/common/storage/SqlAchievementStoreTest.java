package io.github.mcbelial.mcachievement.common.storage;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlAchievementStoreTest {

    @TempDir
    Path folder;

    private String url() {
        return "jdbc:sqlite:" + this.folder.resolve("test.db").toAbsolutePath();
    }

    @Test
    void savesAndLoadsByAccount() {
        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
        final UUID uuid = UUID.randomUUID();
        final Account player = Account.player(uuid);
        final Account identity = new Account(AccountTypes.IDENTITY, uuid);
        final Instant when = Instant.ofEpochMilli(1_700_000_000_000L);

        store.open().join();
        store.saveProgress(player, List.of(AchievementProgress.locked(player, "first_steps").unlockedAt(1, when),
                AchievementProgress.locked(player, "explorer"))).join();

        final List<AchievementProgress> loaded = store.loadProgress(player).join();
        assertEquals(2, loaded.size());
        final AchievementProgress first = loaded.stream()
                .filter(record -> record.achievementId().equals("first_steps")).findFirst().orElseThrow();
        assertEquals(Optional.of(when), first.unlockedAt());
        assertEquals(player, first.account());

        // The same UUID under another account type is another account.
        assertTrue(store.loadProgress(identity).join().isEmpty());
        store.close().join();
    }

    @Test
    void migratesAPlayerKeyedTableInPlace() throws Exception {
        final UUID uuid = UUID.randomUUID();
        try (Connection connection = DriverManager.getConnection(url());
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE mcachievement_progress (player_id VARCHAR(36) NOT NULL, "
                    + "achievement_id VARCHAR(128) NOT NULL, tier INT NOT NULL, unlocked_at BIGINT, "
                    + "PRIMARY KEY (player_id, achievement_id))");
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO mcachievement_progress VALUES (?, 'first_steps', 1, 1700000000000)")) {
                insert.setString(1, uuid.toString());
                insert.executeUpdate();
            }
        }

        final var store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
        store.open().join();

        final List<AchievementProgress> loaded = store.loadProgress(Account.player(uuid)).join();
        assertEquals(1, loaded.size());
        assertEquals("first_steps", loaded.get(0).achievementId());
        assertTrue(loaded.get(0).isUnlocked());
        store.close().join();

        try (Connection connection = DriverManager.getConnection(url());
             ResultSet tables = connection.getMetaData().getTables(null, null, "mcachievement_progress_v010", null)) {
            assertFalse(tables.next(), "the legacy table is dropped once its rows are copied");
        }
    }
}
