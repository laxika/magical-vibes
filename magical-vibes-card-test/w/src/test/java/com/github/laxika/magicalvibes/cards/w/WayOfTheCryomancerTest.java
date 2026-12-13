package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WayOfTheCryomancer.class, LilianaVess.class, Shock.class, RuneclawBear.class})
class WayOfTheCryomancerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJace() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new WayOfTheCryomancer()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(jace()).satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(5));
    }

    @Test
    @DisplayName("The granted −3 copies the next instant cast this turn, and only that one")
    void grantedAbilityCopiesNextInstant() {
        Permanent liliana = readyLiliana();
        int loyalty = liliana.getCounterCount(CounterType.LOYALTY);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();
        assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(loyalty - 3);

        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player2, 16);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 14);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The copy does not trigger for a creature spell")
    void ignoresCreatureSpell() {
        readyLiliana();
        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new RuneclawBear()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's planeswalker does not gain the −3 ability")
    void opponentPlaneswalkerLacksAbility() {
        harness.addToBattlefield(player1, new WayOfTheCryomancer());
        harness.addToBattlefield(player2, new LilianaVess());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent readyLiliana() {
        harness.addToBattlefield(player1, new WayOfTheCryomancer());
        Permanent liliana = harness.addToBattlefieldAndReturn(player1, new LilianaVess());
        liliana.setCounterCount(CounterType.LOYALTY, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return liliana;
    }

    private Permanent jace() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
