package io.github.mcbelial.mcachievement.common.central;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import io.github.mcbelial.mcachievement.common.Fixtures;
import io.github.mcengine.mclibs.api.account.Account;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the central store against a small local stand-in of {@code /api/mcachievement}. */
class CentralAchievementStoreTest {

    private static final Account PLAYER = Account.player(UUID.fromString("11111111-2222-3333-4444-555555555555"));
    private static final String PATH = "/api/mcachievement/accounts/player/" + PLAYER.uuid() + "/progress";
    private static final String DEFINITIONS = "/api/mcachievement/definitions";
    private static final Instant WHEN = Instant.ofEpochMilli(1_735_000_000_000L);

    private final Map<String, String> stored = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final CountDownLatch firstWrite = new CountDownLatch(1);
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private volatile boolean holdFirstWrite;
    private volatile int status;
    private HttpServer server;
    private AchievementStore store;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.setExecutor(this.threads);
        this.server.createContext("/", this::answer);
        this.server.start();
        this.store = AchievementStorage.openCentral(url(), "secret", 5);
    }

    @AfterEach
    void stop() {
        this.firstWrite.countDown();
        this.store.close().join();
        this.server.stop(0);
        this.threads.shutdownNow();
    }

    private String url() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort() + "/";
    }

    @Test
    void savesAndLoadsByAccount() {
        this.store.open().join();
        assertTrue(this.store.loadProgress(PLAYER).join().isEmpty());

        final List<AchievementProgress> records = List.of(
                AchievementProgress.locked(PLAYER, "first_steps", "").unlockedAt(1, WHEN),
                AchievementProgress.locked(PLAYER, "explorer", ""));
        this.store.saveProgress(PLAYER, records).join();

        assertEquals(records, this.store.loadProgress(PLAYER).join());
        assertEquals(List.of("GET /health", "GET " + PATH, "PUT " + PATH, "GET " + PATH), this.requests);
        assertEquals(JsonParser.parseString("{\"progress\":["
                + "{\"achievementId\":\"first_steps\",\"scope\":\"\",\"count\":1,\"unlockedAt\":1735000000000},"
                + "{\"achievementId\":\"explorer\",\"scope\":\"\",\"count\":0,\"unlockedAt\":null}]}"),
                JsonParser.parseString(this.stored.get(PATH)));
    }

    @Test
    void definitionsAreSavedReadAndDeleted() {
        final Achievement achievement = Fixtures.rewarded("zombies");
        this.store.saveDefinition(achievement).join();
        assertTrue(this.stored.get(DEFINITIONS + "/zombies").contains("\\\"goal\\\":2"));

        this.stored.put(DEFINITIONS, "{\"definitions\":[{\"id\":\"zombies\",\"definition\":"
                + JsonParser.parseString(this.stored.get(DEFINITIONS + "/zombies")).getAsJsonObject().get("definition")
                + "}]}");
        assertEquals(List.of(achievement), this.store.loadDefinitions().join());

        this.store.deleteDefinition("zombies").join();
        this.store.deleteProgress(PLAYER, "zombies", "").join();
        assertTrue(this.requests.contains("DELETE " + DEFINITIONS + "/zombies"));
        assertTrue(this.requests.contains("DELETE " + PATH + "/zombies?scope="));
    }

    @Test
    void aRefusedCallFails() {
        // 404 is a server older than 1.0.0, which has no such route.
        for (final int refused : new int[] {401, 404, 500}) {
            this.status = refused;
            assertThrows(CompletionException.class, () -> this.store.loadProgress(PLAYER).join());
            assertThrows(CompletionException.class, () -> this.store.saveProgress(PLAYER, List.of()).join());
        }
        this.status = 0;
        this.store.saveProgress(PLAYER, List.of()).join();
    }

    @Test
    void anAbsentServerFailsEveryCall() {
        this.server.stop(0);
        assertThrows(CompletionException.class, () -> this.store.open().join());
        assertThrows(CompletionException.class, () -> this.store.loadProgress(PLAYER).join());
        assertThrows(CompletionException.class, () -> this.store.saveProgress(PLAYER, List.of()).join());
    }

    @Test
    void theLastOfTwoSavesWinsAndCloseWaitsForIt() {
        this.holdFirstWrite = true;
        final CompletableFuture<Void> first = this.store.saveProgress(PLAYER,
                List.of(AchievementProgress.locked(PLAYER, "first_steps", "").unlockedAt(1, WHEN)));
        final CompletableFuture<Void> second = this.store.saveProgress(PLAYER, List.of(
                AchievementProgress.locked(PLAYER, "first_steps", "").unlockedAt(1, WHEN),
                AchievementProgress.locked(PLAYER, "explorer", "").unlockedAt(1, WHEN)));
        final CompletableFuture<Void> closed = this.store.close();
        this.firstWrite.countDown();

        closed.join();
        first.join();
        second.join();
        assertTrue(this.stored.get(PATH).contains("explorer"));
    }

    @Test
    void unusableSettingsAreRefusedAtStart() {
        assertThrows(IllegalArgumentException.class, () -> AchievementStorage.openCentral("", "t", 5));
        assertThrows(IllegalArgumentException.class, () -> AchievementStorage.openCentral(url(), " ", 5));
        assertThrows(IllegalArgumentException.class, () -> AchievementStorage.openCentral(url(), "t", 0));
        assertEquals(AchievementStorage.Backend.CENTRAL, AchievementStorage.parse("central"));
        assertThrows(IllegalArgumentException.class,
                () -> AchievementStorage.open(AchievementStorage.Backend.CENTRAL, Path.of("unused.db")));
    }

    private void answer(final HttpExchange exchange) throws IOException {
        final String method = exchange.getRequestMethod();
        final String path = exchange.getRequestURI().toString();
        this.requests.add(method + " " + path);
        final String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (path.equals("/health")) {
            reply(exchange, 200, "{}");
        } else if (!"Bearer secret".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
            reply(exchange, 401, "{}");
        } else if (this.status != 0) {
            reply(exchange, this.status, "{}");
        } else if (method.equals("DELETE")) {
            reply(exchange, 204, "");
        } else if (method.equals("PUT")) {
            if (this.holdFirstWrite) {
                this.holdFirstWrite = false;
                try {
                    this.firstWrite.await();
                } catch (final InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            this.stored.put(path, body);
            reply(exchange, 204, "");
        } else {
            reply(exchange, 200, this.stored.getOrDefault(path, "{\"progress\":[]}"));
        }
    }

    private static void reply(final HttpExchange exchange, final int status, final String body) throws IOException {
        final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
