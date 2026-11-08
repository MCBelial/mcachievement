package io.github.mcbelial.mcachievement.common.account;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerAccountsTest {

    private static IdentitySource source(final boolean available, final Optional<UUID> identity) {
        return new IdentitySource() {
            @Override
            public boolean isAvailable() {
                return available;
            }

            @Override
            public CompletableFuture<Optional<UUID>> activeIdentity(final UUID playerUuid) {
                return CompletableFuture.completedFuture(identity);
            }
        };
    }

    @Test
    void withoutMCIdentityThePlayerIsTheAccount() {
        final UUID player = UUID.randomUUID();
        assertEquals(Account.player(player), PlayerAccounts.players().of(player).join());
        assertEquals(AccountTypes.PLAYER, PlayerAccounts.players().type());
    }

    @Test
    void withMCIdentityTheActiveIdentityIsTheAccount() {
        final UUID player = UUID.randomUUID();
        final UUID identity = UUID.randomUUID();
        final PlayerAccounts accounts = PlayerAccounts.identities(source(true, Optional.of(identity)));
        assertEquals(new Account(AccountTypes.IDENTITY, identity), accounts.of(player).join());
    }

    @Test
    void anUnreadableIdentityFallsBackToThePlayer() {
        final UUID player = UUID.randomUUID();
        assertEquals(Account.player(player),
                PlayerAccounts.identities(source(false, Optional.of(UUID.randomUUID()))).of(player).join());
        assertEquals(Account.player(player),
                PlayerAccounts.identities(source(true, Optional.empty())).of(player).join());
    }
}
