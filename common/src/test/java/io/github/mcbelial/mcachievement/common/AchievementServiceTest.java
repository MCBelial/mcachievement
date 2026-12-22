package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.account.PlayerAccounts;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AchievementServiceTest {

    private static final Instant NOW = Instant.ofEpochMilli(1_700_000_000_000L);

    private final Account player = Account.player(UUID.randomUUID());

    @TempDir
    Path folder;

    private AchievementStore sqlite() {
        return AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
    }

    private static Achievement achievement(final String id, final int points) {
        return new Achievement(id, AchievementCategory.SPECIAL, id, "", "minecraft:paper", points, false);
    }

    private static AchievementService service(final AchievementStore store) {
        return new AchievementService(
                new CachedAchievementRegistry(List.of(achievement("explorer", 10), achievement("first_steps", 5))),
                new AchievementCache(store), store, Clock.fixed(NOW, ZoneOffset.UTC), PlayerAccounts.players());
    }

    @Test
    void anAwardIsSavedAndScored() {
        final AchievementService service = service(sqlite());

        assertEquals(Optional.of(NOW), service.award(this.player, "explorer").join().orElseThrow().unlockedAt());
        service.award(this.player, "first_steps").join();

        assertEquals(15, service.scoreOf(this.player).join());
        // Another service over the same file reads what the first one saved.
        assertEquals(Set.of("explorer", "first_steps"), service(sqlite()).unlockedOf(this.player).join());
    }

    @Test
    void anUnknownOrRepeatedAwardChangesNothing() {
        final AchievementService service = service(sqlite());

        assertTrue(service.award(this.player, "nope").join().isEmpty());
        assertTrue(service.award(this.player, "explorer").join().isPresent());
        assertTrue(service.award(this.player, "explorer").join().isEmpty());
    }

    @Test
    void aForgottenAccountIsLoadedAgain() {
        final AchievementService service = service(sqlite());
        service.award(this.player, "explorer").join();

        service.flush(this.player).join();
        service.forget(this.player);

        assertTrue(service.progressOf(this.player, "explorer").join().orElseThrow().isUnlocked());
    }
}
