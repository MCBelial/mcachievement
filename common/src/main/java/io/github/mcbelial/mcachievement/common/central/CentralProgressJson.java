package io.github.mcbelial.mcachievement.common.central;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcengine.mclibs.api.account.Account;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The one JSON shape of {@code /api/mcachievement}, in both directions:
 * {@code {"progress":[{"achievementId":"first_steps","scope":"","count":1,"unlockedAt":1735000000000}]}}.
 */
final class CentralProgressJson {

    private CentralProgressJson() {
    }

    /**
     * @param records the records of one account
     * @return the body to send
     */
    static JsonObject write(final List<AchievementProgress> records) {
        final JsonArray progress = new JsonArray();
        for (final AchievementProgress record : records) {
            final JsonObject entry = new JsonObject();
            entry.addProperty("achievementId", record.achievementId());
            entry.addProperty("scope", record.scope());
            entry.addProperty("count", record.count());
            entry.addProperty("unlockedAt", record.unlockedAt().map(Instant::toEpochMilli).orElse(null));
            progress.add(entry);
        }
        final JsonObject body = new JsonObject();
        body.add("progress", progress);
        return body;
    }

    /**
     * @param json    the server's answer
     * @param account the account the request was for
     * @return its records
     */
    static List<AchievementProgress> read(final JsonElement json, final Account account) {
        final List<AchievementProgress> records = new ArrayList<>();
        for (final JsonElement element : json.getAsJsonObject().getAsJsonArray("progress")) {
            final JsonObject entry = element.getAsJsonObject();
            final JsonElement unlockedAt = entry.get("unlockedAt");
            records.add(new AchievementProgress(
                    account,
                    entry.get("achievementId").getAsString(),
                    entry.get("scope").getAsString(),
                    entry.get("count").getAsInt(),
                    unlockedAt == null || unlockedAt.isJsonNull()
                            ? Optional.empty() : Optional.of(Instant.ofEpochMilli(unlockedAt.getAsLong()))));
        }
        return List.copyOf(records);
    }
}
