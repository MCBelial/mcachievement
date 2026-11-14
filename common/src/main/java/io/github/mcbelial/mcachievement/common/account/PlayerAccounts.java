package io.github.mcbelial.mcachievement.common.account;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Turns a player into the account their achievement progress belongs to.
 *
 * <p>A player's account is {@code player} + their UUID. MCIdentity keeps one
 * character per player UUID, wearing one profession at a time, so the
 * profession worn never changes the account.</p>
 */
public interface PlayerAccounts {

    /**
     * Resolves a player's account.
     *
     * @param playerUuid The player.
     * @return A future holding the account; it never completes exceptionally.
     */
    CompletableFuture<Account> of(UUID playerUuid);

    /**
     * Names the account type players resolve to, for logs and the AI tools.
     *
     * @return {@code player}.
     */
    String type();

    /**
     * Players are their own accounts.
     *
     * @return The player resolver.
     */
    static PlayerAccounts players() {
        return new PlayerAccounts() {
            @Override
            public CompletableFuture<Account> of(UUID playerUuid) {
                return CompletableFuture.completedFuture(Account.player(playerUuid));
            }

            @Override
            public String type() {
                return AccountTypes.PLAYER;
            }
        };
    }
}
