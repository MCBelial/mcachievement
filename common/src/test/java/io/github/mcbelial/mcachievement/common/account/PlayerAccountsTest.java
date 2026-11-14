package io.github.mcbelial.mcachievement.common.account;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerAccountsTest {

    @Test
    void thePlayerIsTheAccount() {
        final UUID player = UUID.randomUUID();
        assertEquals(Account.player(player), PlayerAccounts.players().of(player).join());
        assertEquals(AccountTypes.PLAYER, PlayerAccounts.players().type());
    }
}
