package io.github.mcbelial.mcachievement.api.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Who achievement progress belongs to: an {@code account_type} plus an
 * {@code account_uuid}, as MCEconomy keys wallets.
 * <p>
 * The same UUID under two types is two accounts, so a clan and a player that
 * happen to share a UUID never share progress.
 * </p>
 *
 * @param type The account type: one of {@link AccountTypes} or a custom type, see
 *             {@link AccountTypes#isValid(String)}.
 * @param uuid The account's UUID within that type.
 */
public record Account(String type, UUID uuid) {

    /**
     * Checks the values.
     *
     * @throws IllegalArgumentException When the type is malformed.
     */
    public Account {
        Objects.requireNonNull(uuid, "uuid");
        if (!AccountTypes.isValid(type)) {
            throw new IllegalArgumentException("account type must be lower-case snake_case starting with a letter, "
                + "at most " + AccountTypes.MAX_LENGTH + " characters");
        }
    }

    /**
     * A player's account.
     *
     * @param playerUuid The player's UUID.
     * @return The account.
     */
    public static Account player(UUID playerUuid) {
        return new Account(AccountTypes.PLAYER, playerUuid);
    }

    /**
     * Writes the account as {@code type:uuid}, the form the tools and logs use.
     *
     * @return The text.
     */
    @Override
    public String toString() {
        return type + ":" + uuid;
    }
}
