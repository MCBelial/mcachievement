package io.github.mcbelial.mcachievement.engine;

import io.github.mcbelial.mcachievement.bukkit.AbstractMCAchievementPlugin;
import io.github.mcbelial.mcachievement.bukkit.scheduler.BukkitPlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.foliamc.scheduler.FoliaPlatformScheduler;
import io.github.mcbelial.mcachievement.papermc.scheduler.PaperPlatformScheduler;

/**
 * The single entry point of the universal jar, and the {@code main:} in its {@code plugin.yml}.
 *
 * <p>One jar serves SpigotMC, PaperMC and Folia. The server is identified at enable time
 * and the matching scheduler is installed before anything else runs. The three
 * implementations are bundled into this jar rather than shipped separately precisely so
 * that this choice is made at runtime — a server owner does not have to know which server
 * they run. The rest of the lifecycle is inherited from {@link AbstractMCAchievementPlugin}.
 */
public class MCAchievementEnginePlugin extends AbstractMCAchievementPlugin {

    /**
     * The server platforms this jar runs on.
     */
    public enum ServerPlatform {

        /** Folia: regionised, with independently ticking regions. */
        FOLIA,

        /** PaperMC and its downstream forks: one main thread, Folia's scheduler API backported. */
        PAPER,

        /** SpigotMC and its downstream forks: the fallback, with only the classic scheduler. */
        SPIGOT
    }

    @Override
    protected PlatformScheduler createScheduler() {
        final ServerPlatform platform = detectPlatform();
        getLogger().info(() -> "Running on " + platform + "; installing the "
                + platform.name().toLowerCase() + " scheduler.");
        return switch (platform) {
            case FOLIA -> new FoliaPlatformScheduler(this);
            case PAPER -> new PaperPlatformScheduler(this);
            case SPIGOT -> new BukkitPlatformScheduler(this);
        };
    }

    /**
     * Identifies the running server.
     *
     * <p>By class presence rather than by version string or brand, because both of those can
     * be configured to lie. {@code RegionizedServer} exists only on Folia, and Paper's
     * region scheduler interfaces exist on Paper and Folia but not on Spigot.
     *
     * @return the detected platform, defaulting to Spigot when neither marker is present
     */
    private ServerPlatform detectPlatform() {
        if (classExists("io.papermc.paper.threadedregions.RegionizedServer")) {
            return ServerPlatform.FOLIA;
        }
        if (classExists("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler")) {
            return ServerPlatform.PAPER;
        }
        return ServerPlatform.SPIGOT;
    }

    /**
     * Reports whether a class is present at runtime.
     *
     * <p>Catches {@link LinkageError} as well as {@link ClassNotFoundException}: loading a
     * class that exists but whose own dependencies do not fails with
     * {@code NoClassDefFoundError}, and the answer to "is this class usable" is no in both
     * cases.
     *
     * @param className the fully qualified name to probe
     * @return whether the class could be loaded
     */
    private boolean classExists(final String className) {
        try {
            Class.forName(className);
            return true;
        } catch (final ClassNotFoundException | LinkageError absent) {
            return false;
        }
    }
}
