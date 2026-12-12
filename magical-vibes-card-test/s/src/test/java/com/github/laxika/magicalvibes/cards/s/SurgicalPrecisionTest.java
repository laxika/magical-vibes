package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SurgicalPrecision.class, AirElemental.class, GrizzlyBears.class})
class SurgicalPrecisionTest extends BaseCardTest {

    @Test
    @DisplayName("First mode destroys a creature with toughness 4 or greater and gains 1 life")
    void destroysToughCreatureAndGainsLife() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        prepareCard();

        harness.castSorcery(player1, 0, 0, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Air Elemental");
        harness.assertInGraveyard(player2, "Air Elemental");
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("First mode cannot target a creature with toughness less than 4")
    void rejectsLowToughnessCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new AirElemental());
        prepareCard();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("toughness 4 or greater");
    }

    @Test
    @DisplayName("First mode does nothing, including the life gain, if its target becomes illegal")
    void fizzlesWithoutLifeGainWhenTargetBecomesIllegal() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prepareCard();
        harness.castSorcery(player1, 0, 0, target.getId());

        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Surgical Precision");
    }

    @Test
    @DisplayName("Second mode draws a card and gains 2 life")
    void drawsAndGainsTwoLife() {
        harness.addToBattlefield(player2, new AirElemental());
        prepareCard();
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        harness.assertLife(player1, 22);
        harness.assertOnBattlefield(player2, "Air Elemental");
    }

    private void prepareCard() {
        harness.setHand(player1, List.of(new SurgicalPrecision()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
