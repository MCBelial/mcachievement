package io.github.mcbelial.mcachievement.bukkit;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.bukkit.bridge.BukkitAchievementToolPort;
import io.github.mcbelial.mcachievement.bukkit.config.AchievementsConfig;
import io.github.mcbelial.mcachievement.bukkit.config.StorageConfig;
import io.github.mcbelial.mcachievement.bukkit.listener.PlayerAccountListener;
import io.github.mcbelial.mcachievement.common.AchievementAwards;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcbelial.mcachievement.common.UnlockedAchievements;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcbelial.mcachievement.tools.AchievementTools;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * MCAchievement's start and stop on SpigotMC, PaperMC and Folia.
 *
 * <p>The provider is published through Bukkit's {@code ServicesManager}, which is how a
 * third-party plugin obtains it: it asks for {@link MCAchievementProvider} rather than
 * constructing anything, and so is unaffected by this class's internals.
 */
final class MCAchievementLifecycle {

    private static final int CLOSE_SECONDS = 10;

    private final JavaPlugin plugin;

    private MCAchievementProvider provider;
    private AchievementStore store;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCAchievementLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        PluginSettings.load(plugin, DefaultSettings.YAML);

        try {
            this.provider = startProvider();
        } catch (final RuntimeException failure) {
            plugin.getLogger().log(Level.SEVERE, "Could not start the achievement service; disabling.", failure);
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }

        plugin.getServer().getServicesManager()
                .register(MCAchievementProvider.class, this.provider, plugin, ServicePriority.Normal);
        plugin.getServer().getPluginManager().registerEvents(new PlayerAccountListener(this.provider, plugin.getLogger()), plugin);
        registerAgentTools();
        PluginVersions.enable(plugin, "mcachievement", "mcbelial.mcachievement.command.version");
        AgentCommands.enable(plugin, "mcachievement", "mcbelial.mcachievement.command");
        PluginLogs.enable(plugin, "mcachievement", "mcbelial.mcachievement.command");
        plugin.getLogger().info("MCAchievement is enabled. Third-party plugins can request "
                + MCAchievementProvider.class.getName() + " from the services manager.");
    }

    /**
     * Hands the AI tools to MCAgents, when it is running.
     */
    private void registerAgentTools() {
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(AchievementTools.CATEGORY, AchievementTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin, AchievementTools.create(new BukkitAchievementToolPort(plugin, this.provider)));
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        // Unregister first: a provider handed out after this point would outlive its store.
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        this.provider = null;
        if (this.store != null) {
            closeStore();
            this.store = null;
        }
        plugin.getLogger().info("MCAchievement is disabled.");
    }

    /** Waits for the pending writes: a stopping server has no game thread left to protect. */
    private void closeStore() {
        try {
            this.store.close().orTimeout(CLOSE_SECONDS, TimeUnit.SECONDS).join();
        } catch (final CompletionException failure) {
            plugin.getLogger().log(Level.WARNING, "The last achievement progress may not be saved.", failure.getCause());
        }
    }

    /**
     * Assembles the service: the configured store, the cache in front of it, the
     * definitions from the settings, and the provider that ties them together.
     *
     * @return the assembled provider
     */
    private MCAchievementProvider startProvider() {
        final PluginLog log = PluginLogs.of(plugin);
        // The store always saves every record of an account, so the awards say which one is new.
        this.store = log.observe(AchievementStore.class, StorageConfig.open(plugin.getConfig(), plugin.getDataFolder()),
                (method, arguments, answer) -> null);
        this.store.open().exceptionally(failure -> {
            plugin.getLogger().log(Level.SEVERE, "Achievement storage is not ready; progress is not saved until it answers.",
                    failure);
            return null;
        });

        final List<Achievement> definitions = AchievementsConfig.read(plugin.getConfig(), plugin.getLogger());
        plugin.getLogger().info(() -> "Loaded " + definitions.size() + " achievement definitions.");

        final CachedAchievementRegistry registry = new CachedAchievementRegistry(definitions);
        final AchievementCache cache = new AchievementCache(this.store);
        return new MCAchievementProvider(registry, cache, new UnlockedAchievements(registry, cache),
                new AchievementAwards(registry, cache, Clock.systemUTC(), log));
    }
}
