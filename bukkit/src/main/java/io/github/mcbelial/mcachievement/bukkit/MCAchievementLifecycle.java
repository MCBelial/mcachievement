package io.github.mcbelial.mcachievement.bukkit;

import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.bukkit.bridge.ActionToolPort;
import io.github.mcbelial.mcachievement.bukkit.bridge.BukkitServerView;
import io.github.mcbelial.mcachievement.bukkit.command.AchievementCommand;
import io.github.mcbelial.mcachievement.bukkit.config.StorageConfig;
import io.github.mcbelial.mcachievement.bukkit.listener.PlayerAccountListener;
import io.github.mcbelial.mcachievement.bukkit.listener.TriggerListener;
import io.github.mcbelial.mcachievement.common.AccountScopes;
import io.github.mcbelial.mcachievement.common.AchievementAwards;
import io.github.mcbelial.mcachievement.common.AchievementDefinitions;
import io.github.mcbelial.mcachievement.common.AchievementLogEntries;
import io.github.mcbelial.mcachievement.common.AchievementRevocation;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcbelial.mcachievement.common.RewardRunner;
import io.github.mcbelial.mcachievement.common.ScopedProgress;
import io.github.mcbelial.mcachievement.common.TriggerCounter;
import io.github.mcbelial.mcachievement.common.UnlockedAchievements;
import io.github.mcbelial.mcachievement.common.actions.AchievementActions;
import io.github.mcbelial.mcachievement.common.actions.ServerView;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcbelial.mcachievement.tools.AchievementTools;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.account.PlayerScopes;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.PlayerLookupTool;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.bukkit.message.PlayerAlerts;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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
    /** How long a count may stay in memory only, and how late another server's definitions arrive. */
    private static final long SYNC_MILLIS = 30_000;

    private final JavaPlugin plugin;

    private MCAchievementProvider provider;
    private AchievementStore store;
    private PlatformTask sync;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCAchievementLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        PluginSettings.load(plugin, DefaultSettings.YAML);

        PlatformScheduler scheduler = PlatformSchedulers.create(plugin);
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
        plugin.getServer().getPluginManager()
                .registerEvents(new TriggerListener(this.provider, scheduler, plugin.getLogger()), plugin);
        startSync(scheduler);
        enableActions(scheduler);
        PluginVersions.enable(plugin, "mcachievement", "mcbelial.mcachievement.command.version");
        AgentCommands.enable(plugin, "mcachievement", "mcbelial.mcachievement.command");
        PluginLogs.enable(plugin, "mcachievement", "mcbelial.mcachievement.command");
        plugin.getLogger().info("MCAchievement is enabled. Third-party plugins can request "
                + MCAchievementProvider.class.getName() + " from the services manager.");
    }

    /** Loads the definitions, then writes counts and reads definitions every so often. */
    private void startSync(PlatformScheduler scheduler) {
        MCAchievementProvider api = this.provider;
        reload(api);
        this.sync = scheduler.runAsyncTimer(() -> {
            api.flush().exceptionally(failure -> {
                plugin.getLogger().log(Level.WARNING, "Could not save achievement progress.", failure);
                return null;
            });
            reload(api);
        }, SYNC_MILLIS, SYNC_MILLIS);
    }

    private void reload(MCAchievementProvider api) {
        api.reload().exceptionally(failure -> {
            plugin.getLogger().log(Level.WARNING, "Could not read the achievements.", failure);
            return null;
        });
    }

    /** Adds the command, and hands the AI tools to MCAgents when it is running. */
    private void enableActions(PlatformScheduler scheduler) {
        ServerView server = new BukkitServerView(plugin);
        AchievementActions actions = new AchievementActions(this.provider, server, () -> AgentServices.find(plugin));
        PluginCommand command = Objects.requireNonNull(plugin.getCommand("mcachievement"));
        AchievementCommand executor = new AchievementCommand(this.provider, actions, scheduler);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(AchievementTools.CATEGORY, AchievementTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin, AchievementTools.create(new ActionToolPort(plugin, server, actions)));
        AgentServices.register(plugin, List.of(PlayerLookupTool.of(plugin.getServer(), "achievement_get_player_progress",
                "Reads the achievements one player unlocked, with the date, the counts of the others and the score.",
                AchievementTools.CATEGORY, "mcbelial.mcachievement.tool.achievement_get_player_progress",
                player -> progressOf(actions, player))));
    }

    private CompletableFuture<String> progressOf(AchievementActions actions, UUID player) {
        MCAchievementProvider api = this.provider;
        return actions.progressOf(player).whenComplete((text, failure) -> {
            // Nobody else frees an offline player.
            if (plugin.getServer().getPlayer(player) == null) {
                api.unload(Account.player(player));
            }
        });
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        // Unregister first: a provider handed out after this point would outlive its store.
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (this.sync != null) {
            this.sync.cancel();
            this.sync = null;
        }
        if (this.store != null && this.provider != null) {
            saveCounts();
        }
        this.provider = null;
        if (this.store != null) {
            closeStore();
            this.store = null;
        }
        plugin.getLogger().info("MCAchievement is disabled.");
    }

    private void saveCounts() {
        try {
            this.provider.flush().orTimeout(CLOSE_SECONDS, TimeUnit.SECONDS).join();
        } catch (final CompletionException failure) {
            plugin.getLogger().log(Level.WARNING, "The last achievement progress may not be saved.", failure.getCause());
        }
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
     * Assembles the service: the configured store, the cache in front of it, and the
     * provider that ties them together.
     *
     * @return the assembled provider
     */
    private MCAchievementProvider startProvider() {
        final PluginLog log = PluginLogs.of(plugin);
        this.store = log.observe(AchievementStore.class, StorageConfig.open(plugin.getConfig(), plugin.getDataFolder()),
                AchievementLogEntries::describe);
        this.store.open().exceptionally(failure -> {
            plugin.getLogger().log(Level.SEVERE, "Achievement storage is not ready; progress is not saved until it answers.",
                    failure);
            return null;
        });

        final Clock clock = Clock.systemUTC();
        final CachedAchievementRegistry registry = new CachedAchievementRegistry(List.of());
        final AchievementCache cache = new AchievementCache(this.store);
        // Looked up on each call: a realm plugin may start after this one.
        final AccountScopes scopes = new AccountScopes(
                () -> plugin.getServer().getServicesManager().load(PlayerScopes.class));
        final RewardRunner rewards = new RewardRunner(() -> AgentServices.find(plugin),
                uuid -> Optional.ofNullable(plugin.getServer().getOfflinePlayer(uuid)).map(OfflinePlayer::getName), log,
                plugin.getLogger()::warning);
        final ScopedProgress progress = new ScopedProgress(scopes, cache);
        final PlayerAlerts alerts = new PlayerAlerts(plugin, Messages.of(ChatColor.GOLD, "MCAchievement"));
        final AchievementAwards awards = new AchievementAwards(registry, cache, scopes, rewards, clock, log,
                (account, text) -> {
                    if (AccountTypes.PLAYER.equals(account.type())) {
                        alerts.good(account.uuid(), "unlocked", text);
                    }
                });
        return new MCAchievementProvider(registry, cache, progress, new UnlockedAchievements(registry, progress), awards,
                new TriggerCounter(registry, cache, scopes, awards, clock, log),
                new AchievementDefinitions(this.store, registry, cache),
                new AchievementRevocation(this.store, cache, scopes), rewards);
    }
}
