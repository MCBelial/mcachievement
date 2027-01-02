package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.model.Trigger;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Lists achievements and progress as text. A hidden achievement is shown only to an editor
 * and to whoever unlocked it.
 */
final class AchievementViews {

    private static final DateTimeFormatter UNLOCKED_AT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm z", Locale.ENGLISH);

    private final MCAchievementProvider provider;
    private final Predicate<ToolCaller> editor;

    AchievementViews(final MCAchievementProvider provider, final Predicate<ToolCaller> editor) {
        this.provider = provider;
        this.editor = editor;
    }

    CompletableFuture<String> list(final ToolCaller caller) {
        final List<Achievement> all = this.provider.definitions();
        if (all.isEmpty()) {
            return Answers.of("This server has no achievements.");
        }
        return progress(caller).thenApply(records -> {
            final StringBuilder out = new StringBuilder("Achievements:");
            long hidden = 0;
            for (final Achievement achievement : all) {
                if (!visible(caller, achievement, records)) {
                    hidden++;
                    continue;
                }
                out.append("\n- ").append(line(achievement));
            }
            if (hidden > 0) {
                out.append("\nPlus ").append(hidden).append(" hidden.");
            }
            return out.toString();
        });
    }

    CompletableFuture<String> mine(final ToolCaller caller) {
        if (caller.playerUuid().isEmpty()) {
            return Answers.of("Error: Only a player has progress of their own.");
        }
        return progress(caller).thenApply(records -> summary(records, false));
    }

    /** {@return a future with the progress of any player, one part for each realm} */
    CompletableFuture<String> of(final UUID player) {
        return this.provider.everyProgressOf(Account.player(player)).thenApply(records -> records.isEmpty()
                ? "No achievement progress."
                : records.stream().collect(Collectors.groupingBy(AchievementProgress::scope, TreeMap::new,
                        Collectors.toList())).entrySet().stream()
                        .map(scope -> (scope.getKey().isEmpty() ? "" : "Realm " + scope.getKey() + ": ")
                                + summary(scope.getValue(), true))
                        .collect(Collectors.joining("\n")));
    }

    /** Writes the records of one scope. */
    private String summary(final List<AchievementProgress> records, final boolean showHidden) {
        final Map<String, AchievementProgress> byId = records.stream()
                .collect(Collectors.toMap(AchievementProgress::achievementId, Function.identity()));
        final StringBuilder lines = new StringBuilder();
        int unlocked = 0;
        int score = 0;
        for (final Achievement achievement : this.provider.definitions()) {
            final AchievementProgress record = byId.get(achievement.id());
            if (record != null && record.isUnlocked()) {
                unlocked++;
                score += achievement.points();
                lines.append("\n- ").append(achievement.name()).append(" (").append(achievement.id())
                        .append("): unlocked ").append(UNLOCKED_AT.format(record.unlockedAt().get()
                                .atZone(ZoneId.systemDefault())));
            } else if (record != null && (showHidden || !achievement.hidden())) {
                lines.append("\n- ").append(achievement.name()).append(" (").append(achievement.id())
                        .append("): ").append(record.count()).append('/').append(achievement.goal());
            }
        }
        return "Unlocked " + unlocked + " of " + this.provider.definitions().size() + ", score " + score + "." + lines;
    }

    CompletableFuture<String> info(final ToolCaller caller, final String id) {
        return progress(caller).thenApply(records -> this.provider.definition(id)
                .filter(achievement -> visible(caller, achievement, records))
                .map(achievement -> details(caller, achievement, records))
                .orElse(Answers.unknown(id)));
    }

    private String details(
            final ToolCaller caller,
            final Achievement achievement,
            final List<AchievementProgress> records) {

        final StringBuilder out = new StringBuilder(line(achievement))
                .append('\n').append(unlock(achievement));
        records.stream().filter(record -> record.achievementId().equals(achievement.id())).findFirst()
                .ifPresent(record -> out.append("\nYou: ").append(record.isUnlocked() ? "unlocked"
                        : record.count() + "/" + achievement.goal()));
        if (this.editor.test(caller)) {
            out.append("\nIcon: ").append(achievement.icon()).append(", hidden: ").append(achievement.hidden())
                    .append(rewards(achievement));
        }
        return out.toString();
    }

    /** {@return what unlocks it} */
    static String unlock(final Achievement achievement) {
        final Trigger trigger = achievement.trigger();
        return trigger.type() == TriggerType.MANUAL ? "Trigger: manual, so only an award unlocks it"
                : "Trigger: " + trigger.type().code() + (trigger.target().isEmpty() ? "" : " " + trigger.target())
                        + ", count " + achievement.goal();
    }

    /** {@return what an unlock gives, one line each} */
    static String rewards(final Achievement achievement) {
        return achievement.rewards().isEmpty() ? "\nReward: none" : achievement.rewards().stream()
                .map(reward -> "\nReward: " + reward.tool() + " " + reward.arguments()).collect(Collectors.joining());
    }

    private CompletableFuture<List<AchievementProgress>> progress(final ToolCaller caller) {
        return caller.playerUuid().map((UUID uuid) -> this.provider.progressOf(Account.player(uuid)))
                .orElseGet(() -> CompletableFuture.completedFuture(List.of()));
    }

    private boolean visible(
            final ToolCaller caller,
            final Achievement achievement,
            final List<AchievementProgress> records) {

        return !achievement.hidden() || this.editor.test(caller) || records.stream()
                .anyMatch(record -> record.isUnlocked() && record.achievementId().equals(achievement.id()));
    }

    private static String line(final Achievement achievement) {
        return achievement.id() + " (" + achievement.category().getCode() + ", " + achievement.points() + " points): "
                + achievement.name() + (achievement.description().isBlank() ? "" : " - " + achievement.description());
    }
}
