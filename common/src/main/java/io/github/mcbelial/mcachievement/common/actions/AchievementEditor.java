package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.Reward;
import io.github.mcbelial.mcachievement.api.model.Trigger;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcbelial.mcachievement.common.storage.DefinitionJson;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Creates, changes and deletes achievements from what a person or an AI gave.
 */
final class AchievementEditor {

    /** Changing one of these changes who gets the rewards. */
    private static final Set<String> REWARDING = Set.of("trigger", "target", "count", "rewards", "add_reward");
    private static final int MAX_NAME = 100;
    private static final int MAX_DESCRIPTION = 500;
    private static final int MAX_GOAL = 1_000_000;

    private final MCAchievementProvider provider;
    private final ServerView server;
    private final RewardCatalog catalog;

    AchievementEditor(final MCAchievementProvider provider, final ServerView server, final RewardCatalog catalog) {
        this.provider = provider;
        this.server = server;
        this.catalog = catalog;
    }

    CompletableFuture<String> create(final ToolCaller caller, final Map<String, Object> arguments) {
        final String id = ToolArguments.text(arguments, "id");
        if (this.provider.definition(id).isPresent()) {
            return Answers.of("Error: There is an achievement '" + id + "' already.");
        }
        return save(caller, arguments, null, "Created ");
    }

    CompletableFuture<String> edit(final ToolCaller caller, final Map<String, Object> arguments) {
        final String id = ToolArguments.text(arguments, "id");
        final Optional<Achievement> old = this.provider.definition(id);
        return old.isEmpty() ? Answers.of(Answers.unknown(id)) : save(caller, arguments, old.get(), "Changed ");
    }

    CompletableFuture<String> delete(final String id) {
        return this.provider.delete(id)
                .thenApply(deleted -> deleted ? "Deleted " + id + " and its progress." : Answers.unknown(id));
    }

    private CompletableFuture<String> save(
            final ToolCaller caller,
            final Map<String, Object> arguments,
            final Achievement old,
            final String done) {

        final Achievement next;
        try {
            next = read(arguments, old);
        } catch (final IllegalArgumentException invalid) {
            return Answers.of("Error: " + invalid.getMessage());
        }
        if (arguments.keySet().stream().anyMatch(REWARDING::contains)) {
            final Optional<String> refusal = next.rewards().stream()
                    .map(reward -> this.catalog.refusal(caller, reward)).filter(Objects::nonNull).findFirst();
            if (refusal.isPresent()) {
                return Answers.of("Error: " + refusal.get());
            }
        }
        return this.provider.save(next).thenApply(saved -> done + next.id() + ".\n" + AchievementViews.unlock(next) + AchievementViews.rewards(next));
    }

    /** The old definition with what was given in place of it. */
    private Achievement read(final Map<String, Object> arguments, final Achievement old) {
        final String id = ToolArguments.text(arguments, "id");
        final String name = text(arguments, "name", old == null ? id : old.name());
        final String description = text(arguments, "description", old == null ? "" : old.description());
        if (name.length() > MAX_NAME || description.length() > MAX_DESCRIPTION) {
            throw new IllegalArgumentException("The name has at most " + MAX_NAME + " characters and the description "
                    + MAX_DESCRIPTION + ".");
        }
        final AchievementCategory category = AchievementCategory.fromCode(
                text(arguments, "category", old == null ? "progression" : old.category().getCode()));
        if (category == null) {
            throw new IllegalArgumentException("category is progression, exploration, combat, gathering or special.");
        }
        final List<Reward> rewards = new ArrayList<>(arguments.containsKey("rewards")
                ? DefinitionJson.rewards(arguments.get("rewards")) : old == null ? List.of() : old.rewards());
        if (arguments.containsKey("add_reward")) {
            rewards.addAll(DefinitionJson.rewards(arguments.get("add_reward")));
        }
        return new Achievement(
                id,
                category,
                name,
                description,
                text(arguments, "icon", old == null ? "minecraft:paper" : old.icon()),
                number(arguments, "points", old == null ? 0 : old.points(), 0),
                arguments.containsKey("hidden") ? Boolean.parseBoolean(ToolArguments.text(arguments, "hidden"))
                        : old != null && old.hidden(),
                trigger(arguments, old == null ? Trigger.MANUAL : old.trigger()),
                number(arguments, "count", old == null ? 1 : old.goal(), 1),
                rewards);
    }

    private Trigger trigger(final Map<String, Object> arguments, final Trigger old) {
        if (!arguments.containsKey("trigger") && !arguments.containsKey("target")) {
            return old;
        }
        final TriggerType type;
        try {
            type = TriggerType.valueOf(text(arguments, "trigger", old.type().code()).toUpperCase(Locale.ROOT));
        } catch (final IllegalArgumentException unknown) {
            throw new IllegalArgumentException("trigger is kill, break, craft, fish, join or manual.");
        }
        // A new kind of trigger does not keep the old target.
        final String target = text(arguments, "target", type == old.type() ? old.target() : "")
                .toLowerCase(Locale.ROOT).replace("minecraft:", "");
        if (!this.server.isTarget(type, target)) {
            throw new IllegalArgumentException("'" + target + "' is nothing the trigger " + type.code()
                    + " can happen to.");
        }
        return new Trigger(type, target);
    }

    private static String text(final Map<String, Object> arguments, final String name, final String fallback) {
        return arguments.containsKey(name) ? ToolArguments.text(arguments, name) : fallback;
    }

    private static int number(final Map<String, Object> arguments, final String name, final int fallback, final int min) {
        if (!arguments.containsKey(name)) {
            return fallback;
        }
        final int value = ToolArguments.integer(arguments, name, -1, -1, MAX_GOAL + 1);
        if (value < min || value > MAX_GOAL) {
            throw new IllegalArgumentException(name + " is a whole number from " + min + " to " + MAX_GOAL + ".");
        }
        return value;
    }
}
