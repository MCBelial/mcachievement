package io.github.mcbelial.mcachievement.api.model;

import java.util.regex.Pattern;

/**
 * Well-known {@link Account#type() account types}, and what any type must look
 * like.
 * <p>
 * The type is free-form: a plugin that keeps clans, towns or guilds files their
 * progress under a type of its own. The constants here name the types with
 * agreed meaning, spelled as MCEconomy spells them, so every plugin reading the
 * account agrees on them.
 * </p>
 */
public final class AccountTypes {

    /**
     * A player. The account UUID is the player UUID. Used when MCIdentity is not
     * installed.
     */
    public static final String PLAYER = "player";

    /**
     * An MCIdentity identity. The account UUID is the identity UUID, never the
     * player UUID, so each identity a player owns keeps its own progress.
     */
    public static final String IDENTITY = "identity";

    /**
     * A clan. The account UUID is the clan's UUID, as the clan plugin names it.
     */
    public static final String CLAN = "clan";

    /**
     * The longest type allowed, the width MCEconomy and the central server use.
     */
    public static final int MAX_LENGTH = 50;

    /**
     * What a type looks like: a lower-case letter, then up to 49 lower-case
     * letters, digits or underscores.
     */
    private static final Pattern TYPE = Pattern.compile("^[a-z][a-z0-9_]{0," + (MAX_LENGTH - 1) + "}$");

    private AccountTypes() {
    }

    /**
     * Reports whether a type is well formed.
     *
     * @param type The type.
     * @return True for lower-case snake_case of 1 to {@value #MAX_LENGTH} characters starting with a letter.
     */
    public static boolean isValid(String type) {
        return type != null && TYPE.matcher(type).matches();
    }
}
