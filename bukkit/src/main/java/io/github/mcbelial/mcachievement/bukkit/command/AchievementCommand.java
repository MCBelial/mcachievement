package io.github.mcbelial.mcachievement.bukkit.command;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcbelial.mcachievement.common.actions.AchievementActions;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Runs the subcommands. Help and tab completion show only what the reader may use. */
public final class AchievementCommand implements TabExecutor {

    private final MCAchievementProvider provider;
    private final AchievementActions actions;
    private final PlatformScheduler scheduler;

    /**
     * @param provider  the achievement ids for tab completion
     * @param actions   does the work
     * @param scheduler answers on the sender's thread
     */
    public AchievementCommand(MCAchievementProvider provider, AchievementActions actions, PlatformScheduler scheduler) {
        this.provider = provider;
        this.actions = actions;
        this.scheduler = scheduler;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            Arrays.stream(Subcommand.values()).filter(sub -> sender.hasPermission(sub.permission()))
                    .forEach(sub -> usage(sender, label, sub));
            return true;
        }
        Optional<Subcommand> found = allowed(sender, args[0]);
        if (found.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Unknown subcommand, or you may not use it. See /" + label + " help.");
            return true;
        }
        Optional<Subcommand.Call> call = found.get().parse(args);
        if (call.isEmpty()) {
            usage(sender, label, found.get());
            return true;
        }
        ToolCaller caller = sender instanceof Player player ? ToolCaller.player(player.getUniqueId()) : ToolCaller.SERVER;
        this.actions.run(call.get().action(), caller, call.get().arguments())
                .thenAccept(answer -> reply(sender, answer));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return words(sender, args).stream().filter(word -> word.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    private List<String> words(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arrays.stream(Subcommand.values()).filter(sub -> sender.hasPermission(sub.permission()))
                    .map(Subcommand::word).toList();
        }
        Optional<Subcommand> found = allowed(sender, args[0]);
        if (found.isEmpty()) {
            return List.of();
        }
        return switch (found.get()) {
            case INFO, DELETE -> args.length == 2 ? ids(sender) : List.of();
            case EDIT -> args.length == 2 ? ids(sender) : args.length == 3 ? Subcommand.FIELDS : List.of();
            case AWARD, REVOKE -> args.length == 2 ? players(sender) : args.length == 3 ? ids(sender) : List.of();
            case REWARD -> args.length == 2 ? List.of("retry", "list", "schema")
                    : !args[1].equalsIgnoreCase("retry") ? List.of()
                    : args.length == 3 ? players(sender) : args.length == 4 ? ids(sender) : List.of();
            default -> List.of();
        };
    }

    /** Hidden achievements are named only to an editor. */
    private List<String> ids(CommandSender sender) {
        boolean editor = sender.hasPermission(Subcommand.EDIT.permission());
        return this.provider.definitions().stream().filter(achievement -> editor || !achievement.hidden())
                .map(Achievement::id).toList();
    }

    private static List<String> players(CommandSender sender) {
        return sender.getServer().getOnlinePlayers().stream().map(Player::getName).toList();
    }

    private static Optional<Subcommand> allowed(CommandSender sender, String word) {
        return Arrays.stream(Subcommand.values())
                .filter(sub -> sub.word().equalsIgnoreCase(word) && sender.hasPermission(sub.permission())).findFirst();
    }

    private static void usage(CommandSender sender, String label, Subcommand sub) {
        sender.sendMessage(ChatColor.GRAY + "  /" + label + " " + sub.usage());
    }

    private void reply(CommandSender sender, String answer) {
        Runnable send = () -> answer.lines().forEach(sender::sendMessage);
        if (sender instanceof Player player) {
            this.scheduler.runForEntity(player, send);
        } else {
            this.scheduler.runGlobal(send);
        }
    }
}
