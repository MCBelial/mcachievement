package io.github.mcbelial.mcachievement.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.storage.DefinitionJson;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.CentralServerException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Keeps progress on the MCEngine central server, under {@code /api/mcachievement}, so every
 * server of a network shares it.
 *
 * <p>A call that did not work fails its future. A failed read is never answered as an empty
 * list, because an award the account already has would then count as new.
 */
public final class CentralAchievementStore implements AchievementStore {

    private static final int NOT_FOUND = 404;
    private static final String DEFINITIONS = "/api/mcachievement/definitions";

    private final CentralHttpClient http;

    /**
     * The last write of each account that is still on its way. The next one starts only when it
     * has ended, so that writes end in the order they were asked for.
     */
    private final Map<Account, CompletableFuture<Void>> writes = new ConcurrentHashMap<>();

    /**
     * @param url            the base URL of the central server
     * @param token          an issued key of the server, or its master key
     * @param timeoutSeconds how long to wait for a connection and for an answer
     * @throws IllegalArgumentException if the URL is not https (http is allowed to this machine), the token is blank or the
     *                                  timeout is not positive
     */
    public CentralAchievementStore(final String url, final String token, final int timeoutSeconds) {
        if (token.isBlank()) {
            throw new IllegalArgumentException("central_server.token must be set");
        }
        if (timeoutSeconds < 1) {
            throw new IllegalArgumentException("central_server.timeout_seconds must be 1 or more");
        }
        this.http = new CentralHttpClient(url, token, Duration.ofSeconds(timeoutSeconds));
    }

    /** Checks that the server answers. It creates its own tables, and later calls do not wait for this. */
    @Override
    public CompletableFuture<Void> open() {
        return this.http.checkHealth();
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> loadProgress(final Account account) {
        final String path = path(account);
        return this.http.read(path, null, json -> CentralProgressJson.read(json, account)).thenApply(records -> {
            if (records == null) {
                // An unknown account is an empty list, so 404 is a server without this route.
                throw new CentralServerException("GET", path, NOT_FOUND);
            }
            return records;
        });
    }

    @Override
    public CompletableFuture<Void> saveProgress(final Account account, final List<AchievementProgress> progress) {
        Objects.requireNonNull(account, "account must not be null");
        final JsonObject body = CentralProgressJson.write(progress);
        return inTurn(account, () -> this.http.write("PUT", path(account), body));
    }

    @Override
    public CompletableFuture<Void> deleteProgress(final Account account, final String achievementId, final String scope) {
        // The id is checked by the definition and the scope is a UUID or empty, so neither needs escaping.
        return inTurn(account, () -> this.http.write("DELETE",
                path(account) + "/" + achievementId + "?scope=" + scope, null));
    }

    @Override
    public CompletableFuture<List<Achievement>> loadDefinitions() {
        return this.http.read(DEFINITIONS, null, json -> {
            final List<Achievement> definitions = new ArrayList<>();
            for (final JsonElement element : json.getAsJsonObject().getAsJsonArray("definitions")) {
                final JsonObject entry = element.getAsJsonObject();
                definitions.add(DefinitionJson.read(entry.get("id").getAsString(), entry.get("definition").getAsString()));
            }
            return List.copyOf(definitions);
        }).thenApply(definitions -> {
            if (definitions == null) {
                throw new CentralServerException("GET", DEFINITIONS, NOT_FOUND);
            }
            return definitions;
        });
    }

    @Override
    public CompletableFuture<Void> saveDefinition(final Achievement achievement) {
        final JsonObject body = new JsonObject();
        body.addProperty("definition", DefinitionJson.write(achievement));
        return this.http.write("PUT", DEFINITIONS + "/" + achievement.id(), body);
    }

    @Override
    public CompletableFuture<Void> deleteDefinition(final String achievementId) {
        return this.http.write("DELETE", DEFINITIONS + "/" + achievementId, null);
    }

    private CompletableFuture<Void> inTurn(final Account account, final Supplier<CompletableFuture<Void>> send) {
        final CompletableFuture<Void> write = this.writes.compute(account, (id, previous) ->
                (previous == null ? CompletableFuture.<Void>completedFuture(null) : previous)
                        .handle((done, failure) -> null)
                        .thenCompose(ignored -> send.get()));
        write.whenComplete((done, failure) -> this.writes.remove(account, write));
        return write;
    }

    /** Closes the client once the writes still on their way have ended. */
    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.allOf(this.writes.values().toArray(CompletableFuture[]::new))
                .<Void>handle((done, failure) -> null)
                .whenComplete((done, failure) -> this.http.close());
    }

    /** An account's type and UUID are checked when it is made, so neither needs escaping. */
    private static String path(final Account account) {
        return "/api/mcachievement/accounts/" + account.type() + "/" + account.uuid() + "/progress";
    }
}
