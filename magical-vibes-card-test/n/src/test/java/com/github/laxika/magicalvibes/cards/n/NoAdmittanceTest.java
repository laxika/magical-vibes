package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NoAdmittance.class, GrizzlyBears.class})
class NoAdmittanceTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 3 damage to target creature and creates a Jace token with 1 loyalty")
    void killsCreatureAndEmpowersJace() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castNoAdmittance(bears.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals 3 damage to target player")
    void damagesPlayer() {
        harness.setLife(player2, 20);
        castNoAdmittance(player2.getId());

        harness.assertLife(player2, 17);
        assertThat(jaceTokens()).hasSize(1);
    }

    @Test
    @DisplayName("Adds a loyalty counter to an existing Jace token instead of creating another")
    void empowersExistingJace() {
        harness.setLife(player2, 20);
        castNoAdmittance(player2.getId());
        castNoAdmittance(player2.getId());

        harness.assertLife(player2, 14);
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    private void castNoAdmittance(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new NoAdmittance()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorcery(player1, 0, targetId);
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
