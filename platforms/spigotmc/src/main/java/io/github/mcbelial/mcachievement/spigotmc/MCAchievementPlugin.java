package io.github.mcbelial.mcachievement.spigotmc;

import io.github.mcbelial.mcachievement.bukkit.AbstractMCAchievementPlugin;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.BukkitPlatformScheduler;

/**
 * The SpigotMC entry point, for a server owner who installs the SpigotMC-only jar.
 *
 * <p>The universal engine jar is the artifact that is released; this one exists so the
 * platform can be built and tested on its own. Everything but the scheduler is inherited
 * from {@link AbstractMCAchievementPlugin}.
 */
public class MCAchievementPlugin extends AbstractMCAchievementPlugin {

    @Override
    protected PlatformScheduler createScheduler() {
        return new BukkitPlatformScheduler(this);
    }
}
