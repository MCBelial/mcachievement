package io.github.mcbelial.mcachievement.bukkit.command;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Each subcommand with its usage, and how its words become the arguments of an action. */
enum Subcommand {

    LIST("list"),
    PROGRESS("progress"),
    INFO("info <id>"),
    CREATE("create <id> <trigger[:target]> <count> <name...>"),
    EDIT("edit <id> <name|description|category|icon|points|hidden|trigger|count|reward> <value...>"),
    DELETE("delete <id>"),
    AWARD("award <player> <id>"),
    REVOKE("revoke <player> <id>"),
    REWARD("reward retry <player> <id> | reward list | reward schema <tool>");

    static final List<String> FIELDS = List.of(
            "name", "description", "category", "icon", "points", "hidden", "trigger", "count", "reward");

    private final String usage;

    Subcommand(String usage) {
        this.usage = usage;
    }

    /** The action to run and what to give it. */
    record Call(String action, Map<String, Object> arguments) {
    }

    String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    String permission() {
        return "mcbelial.mcachievement.command." + word();
    }

    String usage() {
        return this.usage;
    }

    /**
     * @param args every word typed, the subcommand first
     * @return the call, or empty when the words are wrong
     */
    Optional<Call> parse(String[] args) {
        Map<String, Object> values = new LinkedHashMap<>();
        return switch (this) {
            case LIST, PROGRESS -> args.length == 1 ? call(word(), values) : Optional.empty();
            case INFO, DELETE -> {
                if (args.length != 2) {
                    yield Optional.empty();
                }
                values.put("id", args[1]);
                yield call(word(), values);
            }
            case AWARD, REVOKE -> args.length == 3 ? call(word(), target(values, args[1], args[2])) : Optional.empty();
            case CREATE -> {
                if (args.length < 5) {
                    yield Optional.empty();
                }
                values.put("id", args[1]);
                trigger(values, args[2]);
                values.put("count", args[3]);
                values.put("name", rest(args, 4));
                yield call(word(), values);
            }
            case EDIT -> edit(args, values);
            case REWARD -> reward(args, values);
        };
    }

    private static Optional<Call> edit(String[] args, Map<String, Object> values) {
        if (args.length < 4 || !FIELDS.contains(args[2])) {
            return Optional.empty();
        }
        values.put("id", args[1]);
        String value = rest(args, 3);
        switch (args[2]) {
            case "trigger" -> trigger(values, value);
            case "reward" -> {
                // "none", or a tool name and its arguments as JSON.
                if (value.equals("none")) {
                    values.put("rewards", List.of());
                } else if (args.length < 5 || !args[3].matches("[a-zA-Z0-9_]+")) {
                    return Optional.empty();
                } else {
                    values.put("add_reward", "{\"tool\":\"" + args[3] + "\",\"arguments\":" + rest(args, 4) + "}");
                }
            }
            default -> values.put(args[2], value);
        }
        return call("edit", values);
    }

    private static Optional<Call> reward(String[] args, Map<String, Object> values) {
        if (args.length == 4 && args[1].equalsIgnoreCase("retry")) {
            return call("retry", target(values, args[2], args[3]));
        }
        if (args.length == 2 && args[1].equalsIgnoreCase("list")) {
            return call("rewards", values);
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("schema")) {
            values.put("tool", args[2]);
            return call("reward_schema", values);
        }
        return Optional.empty();
    }

    private static Map<String, Object> target(Map<String, Object> values, String player, String id) {
        values.put("player", player);
        values.put("id", id);
        return values;
    }

    private static void trigger(Map<String, Object> values, String text) {
        String[] parts = text.split(":", 2);
        values.put("trigger", parts[0]);
        values.put("target", parts.length == 2 ? parts[1] : "");
    }

    private static String rest(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    private static Optional<Call> call(String action, Map<String, Object> values) {
        return Optional.of(new Call(action, values));
    }
}
