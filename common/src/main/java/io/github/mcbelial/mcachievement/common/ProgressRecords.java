package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.ArrayList;
import java.util.List;

/** Finds and replaces one record among those of an account. */
final class ProgressRecords {

    private ProgressRecords() {
    }

    /** {@return the record of an achievement in a scope, a locked one when there is none} */
    static AchievementProgress find(
            final List<AchievementProgress> records,
            final Account account,
            final String achievementId,
            final String scope) {

        return records.stream()
                .filter(record -> record.achievementId().equals(achievementId) && record.scope().equals(scope))
                .findFirst()
                .orElseGet(() -> AchievementProgress.locked(account, achievementId, scope));
    }

    /** {@return the records with this one in place of the same achievement and scope} */
    static List<AchievementProgress> with(final List<AchievementProgress> records, final AchievementProgress changed) {
        final List<AchievementProgress> updated = new ArrayList<>(records);
        updated.removeIf(record -> record.achievementId().equals(changed.achievementId())
                && record.scope().equals(changed.scope()));
        updated.add(changed);
        return updated;
    }
}
