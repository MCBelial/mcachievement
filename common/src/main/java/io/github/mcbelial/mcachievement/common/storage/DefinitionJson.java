package io.github.mcbelial.mcachievement.common.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.ToNumberPolicy;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.Reward;
import io.github.mcbelial.mcachievement.api.model.Trigger;
import io.github.mcbelial.mcachievement.api.model.TriggerType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The JSON a definition is stored as, everything but its id. */
public final class DefinitionJson {

    private static final Gson GSON = new GsonBuilder()
            .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create();

    private DefinitionJson() {
    }

    /**
     * @param achievement the definition
     * @return its JSON
     */
    public static String write(final Achievement achievement) {
        final JsonObject json = new JsonObject();
        json.addProperty("category", achievement.category().getCode());
        json.addProperty("name", achievement.name());
        json.addProperty("description", achievement.description());
        json.addProperty("icon", achievement.icon());
        json.addProperty("points", achievement.points());
        json.addProperty("hidden", achievement.hidden());
        json.addProperty("trigger", achievement.trigger().type().code());
        json.addProperty("target", achievement.trigger().target());
        json.addProperty("goal", achievement.goal());
        json.add("rewards", GSON.toJsonTree(achievement.rewards()));
        return json.toString();
    }

    /**
     * @param id   the id of the definition
     * @param text what {@link #write} made
     * @return the definition
     */
    public static Achievement read(final String id, final String text) {
        final JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        return new Achievement(
                id,
                AchievementCategory.fromCode(json.get("category").getAsString()),
                json.get("name").getAsString(),
                json.get("description").getAsString(),
                json.get("icon").getAsString(),
                json.get("points").getAsInt(),
                json.get("hidden").getAsBoolean(),
                new Trigger(TriggerType.valueOf(json.get("trigger").getAsString().toUpperCase(Locale.ROOT)),
                        json.get("target").getAsString()),
                json.get("goal").getAsInt(),
                rewards(json.getAsJsonArray("rewards")));
    }

    /**
     * Reads rewards as stored or as a person or an AI gives them: one object or an array of
     * {@code {"tool": name, "arguments": {}}}, as values or as JSON text.
     *
     * @param value the value
     * @return the rewards
     * @throws IllegalArgumentException if it is no such thing
     */
    public static List<Reward> rewards(final Object value) {
        try {
            JsonElement json = value instanceof JsonElement element ? element
                    : value instanceof String text ? JsonParser.parseString(text) : GSON.toJsonTree(value);
            if (json.isJsonObject()) {
                final JsonArray one = new JsonArray();
                one.add(json);
                json = one;
            }
            final List<Reward> rewards = new ArrayList<>();
            for (final JsonElement element : json.getAsJsonArray()) {
                final JsonObject entry = element.getAsJsonObject();
                @SuppressWarnings("unchecked")
                final Map<String, Object> arguments = entry.has("arguments")
                        ? GSON.fromJson(entry.get("arguments"), Map.class) : Map.of();
                rewards.add(new Reward(entry.get("tool").getAsString(), arguments));
            }
            return rewards;
        } catch (final RuntimeException invalid) {
            throw new IllegalArgumentException("A reward is {\"tool\": name, \"arguments\": {...}} with no null values.");
        }
    }
}
