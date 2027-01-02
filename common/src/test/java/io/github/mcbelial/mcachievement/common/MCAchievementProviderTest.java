package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MCAchievementProviderTest {

    private static final Instant NOW = Instant.ofEpochMilli(1_700_000_000_000L);

    private final Account player = Account.player(UUID.randomUUID());

    @TempDir
    Path folder;

    private AchievementStore sqlite() {
        return AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
    }

    private static Achievement achievement(final String id, final int points) {
        return Fixtures.achievement(id, points);
    }

    private static MCAchievementProvider service(final AchievementStore store) {
        return service(store, new AchievementCache(store));
    }

    private static MCAchievementProvider service(final AchievementStore store, final AchievementCache cache) {
        final CachedAchievementRegistry registry =
                new CachedAchievementRegistry(List.of(achievement("explorer", 10), achievement("first_steps", 5)));
        return Fixtures.provider(registry, cache, store, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void onlyAnUnlockIsWritten() {
        final List<String> written = new ArrayList<>();
        final AchievementCache cache = new AchievementCache(sqlite());
        final CachedAchievementRegistry registry = new CachedAchievementRegistry(List.of(achievement("explorer", 10)));
        final PluginLog log =
                PluginLog.to(entry -> written.add(entry.type() + " " + entry.playerId() + " " + entry.attributes()));
        final AchievementAwards awards = new AchievementAwards(registry, cache, new AccountScopes(() -> null),
                new RewardRunner(Optional::empty, uuid -> Optional.empty(), log, text -> { }), Clock.systemUTC(), log,
                (account, text) -> { });
        awards.award(this.player, "nope").join();
        awards.award(this.player, "explorer").join();
        awards.award(this.player, "explorer").join();
        assertEquals(List.of("achievement.unlocked " + this.player.uuid() + " {achievement=explorer}"), written);
    }

    @Test
    void anAwardIsSavedAndScored() {
        final MCAchievementProvider service = service(sqlite());

        assertEquals(Optional.of(NOW), service.award(this.player, "explorer").join().orElseThrow().unlockedAt());
        service.award(this.player, "first_steps").join();

        assertEquals(15, service.scoreOf(this.player).join());
        // Another service over the same file reads what the first one saved.
        assertEquals(Set.of("explorer", "first_steps"), service(sqlite()).unlockedOf(this.player).join());
    }

    @Test
    void anUnknownOrRepeatedAwardChangesNothing() {
        final MCAchievementProvider service = service(sqlite());

        assertTrue(service.award(this.player, "nope").join().isEmpty());
        assertTrue(service.award(this.player, "explorer").join().isPresent());
        assertTrue(service.award(this.player, "explorer").join().isEmpty());
    }

    @Test
    void aForgottenAccountIsLoadedAgain() {
        final MCAchievementProvider service = service(sqlite());
        service.award(this.player, "explorer").join();

        service.unload(this.player).join();

        assertTrue(service.progressOf(this.player, "explorer").join().orElseThrow().isUnlocked());
    }

    @Test
    void memoryStorageLoadsAndAwards() {
        final MCAchievementProvider service = service(
                AchievementStorage.open(AchievementStorage.Backend.MEMORY, this.folder.resolve("unused.db")));

        assertTrue(service.progressOf(this.player).join().isEmpty());
        assertTrue(service.award(this.player, "explorer").join().isPresent());
        assertEquals(Set.of("explorer"), service.unlockedOf(this.player).join());
    }

    @Test
    void onlyOneOfTwoAwardsAtTheSameTimeSucceeds() {
        final HeldStore store = new HeldStore();
        final MCAchievementProvider service = service(store);

        final var first = service.award(this.player, "explorer");
        final var second = service.award(this.player, "explorer");
        store.finishLoad(List.of());

        assertEquals(1, Stream.of(first, second).filter(award -> award.join().isPresent()).count());
        assertEquals(1, store.saves.size());
    }

    @Test
    void anAwardKeepsEarlierProgressWhenThePlayerLeavesMeanwhile() {
        final HeldStore store = new HeldStore();
        final AchievementCache cache = new AchievementCache(store);
        final MCAchievementProvider service = service(store, cache);
        final List<AchievementProgress> saved =
                List.of(AchievementProgress.locked(this.player, "first_steps", "").unlockedAt(1, NOW));

        // Registered on both sides of the award, so one runs between the load and the award
        // whichever order the load runs its callbacks in.
        service.progressOf(this.player).thenRun(() -> cache.unload(this.player));
        final var award = service.award(this.player, "explorer");
        service.progressOf(this.player).thenRun(() -> cache.unload(this.player));
        // The account can be dropped during the second load too, which then is read once more.
        store.finishLoad(saved);
        store.finishLoad(saved);
        store.finishLoad(saved);

        assertTrue(award.join().isPresent());
        assertEquals(2, store.saves.getLast().size());
    }

    @Test
    void unloadWritesOnlyWhatTheStorageDoesNotHave() {
        final HeldStore store = new HeldStore();
        final MCAchievementProvider service = service(store);

        final var award = service.award(this.player, "explorer");
        store.finishLoad(List.of());
        award.join();
        service.unload(this.player).join();
        // Another server may have saved more by now, so what is stored is not written again.
        assertEquals(1, store.saves.size());

        store.failSaves = true;
        final var failed = service.award(this.player, "explorer");
        store.finishLoad(List.of());
        assertTrue(failed.isCompletedExceptionally());
        assertTrue(service.unload(this.player).isCompletedExceptionally());
        store.failSaves = false;
        service.unload(this.player).join();
        assertEquals(4, store.saves.size());
        assertEquals("explorer", store.saves.getLast().getFirst().achievementId());
    }

    @Test
    void anAwardMadeAgainAfterAFailedSaveAnswersOnce() {
        final HeldStore store = new HeldStore();
        final MCAchievementProvider service = service(store);
        final var saved = service.award(this.player, "first_steps");
        store.finishLoad(List.of());
        saved.join();

        store.failSaves = true;
        assertTrue(service.award(this.player, "explorer").isCompletedExceptionally());
        assertTrue(service.award(this.player, "first_steps").join().isEmpty(), "this one is stored");
        store.failSaves = false;

        assertTrue(service.award(this.player, "explorer").join().isPresent());
        assertTrue(service.award(this.player, "explorer").join().isEmpty());
    }

    @Test
    void aLoadTheAccountWasDroppedDuringIsNotKept() {
        final HeldStore store = new HeldStore();
        final MCAchievementProvider service = service(store);
        service.progressOf(this.player);
        service.unload(this.player).join();
        store.finishLoad(List.of());

        final var progress = service.progressOf(this.player);
        store.finishLoad(List.of(AchievementProgress.locked(this.player, "explorer", "").unlockedAt(1, NOW)));

        assertEquals(1, progress.join().size());
    }

    /** A store whose loads end when the test says so. */
    private static final class HeldStore implements AchievementStore {

        private final Deque<CompletableFuture<List<AchievementProgress>>> loads = new ArrayDeque<>();
        private final List<List<AchievementProgress>> saves = new ArrayList<>();
        private boolean failSaves;

        void finishLoad(final List<AchievementProgress> records) {
            if (!this.loads.isEmpty()) {
                this.loads.remove().complete(records);
            }
        }

        @Override
        public CompletableFuture<List<AchievementProgress>> loadProgress(final Account account) {
            final CompletableFuture<List<AchievementProgress>> load = new CompletableFuture<>();
            this.loads.add(load);
            return load;
        }

        @Override
        public CompletableFuture<Void> saveProgress(final Account account, final List<AchievementProgress> records) {
            this.saves.add(records);
            if (this.failSaves) {
                return CompletableFuture.failedFuture(new IllegalStateException("refused"));
            }
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<List<Achievement>> loadDefinitions() {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletableFuture<Void> saveDefinition(final Achievement achievement) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> deleteDefinition(final String achievementId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> deleteProgress(final Account account, final String id, final String scope) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> close() {
            return CompletableFuture.completedFuture(null);
        }
    }
}
