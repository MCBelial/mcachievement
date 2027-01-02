package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.Reward;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.LogDraft;

import java.util.stream.Collectors;

/** Says what a change of the storage writes to the log. */
public final class AchievementLogEntries {

    private AchievementLogEntries() {
    }

    /**
     * Describes a call of the storage. Progress is saved whole, so unlocks and milestones are
     * logged where they happen.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered.
     * @return What changed, or null.
     */
    public static LogDraft describe(final String method, final Object[] arguments, final Object answer) {
        return switch (method) {
            case "saveDefinition" -> {
                final Achievement saved = (Achievement) arguments[0];
                yield LogDraft.audit("achievement.definition_saved").with("achievement", saved.id())
                        .with("trigger", saved.trigger().type().code()).with("target", saved.trigger().target())
                        .with("goal", saved.goal()).with("rewards", saved.rewards().isEmpty() ? null
                                : saved.rewards().stream().map(Reward::tool).collect(Collectors.joining(" ")));
            }
            case "deleteDefinition" -> LogDraft.audit("achievement.definition_deleted").with("achievement", arguments[0]);
            case "deleteProgress" -> LogDraft.audit("achievement.revoked").account((Account) arguments[0])
                    .with("achievement", arguments[1]);
            default -> null;
        };
    }
}
