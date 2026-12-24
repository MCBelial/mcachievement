package io.github.mcbelial.mcachievement.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCAchievementLifecycle};
 * the API of the plugin is {@code MCAchievementProvider}.
 */
public final class MCAchievementPlugin extends JavaPlugin {

    private MCAchievementLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCAchievementLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
