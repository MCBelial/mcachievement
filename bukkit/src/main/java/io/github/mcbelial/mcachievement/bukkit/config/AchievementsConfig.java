package io.github.mcbelial.mcachievement.bukkit.config;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Reads the achievement definitions a server owner lists under {@code achievements:} in
 * {@code config.yml}.
 *
 * <p>Each key is an achievement id. A malformed entry is skipped with one warning naming
 * it, so a typo in one achievement never stops the plugin from enabling with the rest.
 */
public final class AchievementsConfig {

    /** The section holding the definitions. */
    public static final String SECTION = "achievements";

    private AchievementsConfig() {
    }

    /**
     * Reads every well-formed definition.
     *
     * @param root   the plugin's configuration root
     * @param logger where skipped entries are reported
     * @return the definitions, in file order
     */
    public static List<Achievement> read(final ConfigurationSection root, final Logger logger) {
        final ConfigurationSection section = root.getConfigurationSection(SECTION);
        if (section == null) {
            return List.of();
        }
        final List<Achievement> achievements = new ArrayList<>();
        for (final String id : section.getKeys(false)) {
            final ConfigurationSection entry = section.getConfigurationSection(id);
            if (entry == null) {
                logger.warning("Skipping achievement '" + id + "': it is not a section.");
                continue;
            }
            final String categoryCode = entry.getString("category", AchievementCategory.PROGRESSION.getCode());
            final AchievementCategory category = AchievementCategory.fromCode(categoryCode.toLowerCase(Locale.ROOT));
            if (category == null) {
                logger.warning("Skipping achievement '" + id + "': unknown category '" + categoryCode + "'.");
                continue;
            }
            try {
                achievements.add(new Achievement(
                        id,
                        category,
                        entry.getString("name", id),
                        entry.getString("description", ""),
                        entry.getString("icon", "minecraft:paper"),
                        entry.getInt("points", 0),
                        entry.getBoolean("hidden", false)));
            } catch (final IllegalArgumentException invalid) {
                logger.warning("Skipping achievement '" + id + "': " + invalid.getMessage());
            }
        }
        return List.copyOf(achievements);
    }
}
