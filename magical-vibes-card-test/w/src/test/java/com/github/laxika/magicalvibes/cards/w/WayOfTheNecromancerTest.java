package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WayOfTheNecromancer.class, GrizzlyBears.class, Shock.class})
class WayOfTheNecromancerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with 2 loyalty")
    void entersEmpowersJace() {
        castAndResolveWay();

        assertThat(jaceTokens(player1)).hasSize(1);
        assertThat(jaceTokens(player1).getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature you control dying puts a loyalty counter on each planeswalker you control")
    void ownCreatureDeathAddsLoyalty() {
        castAndResolveWay();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        killWithShock(bears);

        assertThat(jaceTokens(player1).getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's creature dying adds no loyalty")
    void opponentCreatureDeathDoesNothing() {
        castAndResolveWay();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        killWithShock(bears);

        assertThat(jaceTokens(player1).getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    private void castAndResolveWay() {
        harness.setHand(player1, List.of(new WayOfTheNecromancer()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void killWithShock(Permanent creature) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
