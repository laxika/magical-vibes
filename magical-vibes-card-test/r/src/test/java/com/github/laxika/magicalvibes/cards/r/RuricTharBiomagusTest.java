package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RuricTharBiomagus.class, Shock.class, GrizzlyBears.class})
class RuricTharBiomagusTest extends BaseCardTest {

    @Test
    @DisplayName("A noncreature spell triggers both prowess instances, giving +2/+2 until end of turn")
    void noncreatureSpellTriggersProwessTwice() {
        Permanent ruric = harness.addToBattlefieldAndReturn(player1, new RuricTharBiomagus());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, bears.getId());

        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, ruric)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, ruric)).isEqualTo(8);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, ruric)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, ruric)).isEqualTo(6);
    }

    @Test
    @DisplayName("A creature spell does not trigger prowess")
    void creatureSpellDoesNotTriggerProwess() {
        Permanent ruric = harness.addToBattlefieldAndReturn(player1, new RuricTharBiomagus());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, ruric)).isEqualTo(4);
    }

    @Test
    @DisplayName("Draws a card when an opponent's spell targets it")
    void drawsWhenOpponentSpellTargetsIt() {
        Permanent ruric = harness.addToBattlefieldAndReturn(player1, new RuricTharBiomagus());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, ruric.getId());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Does not draw when its controller's own spell targets it")
    void ownSpellTargetingDoesNotDraw() {
        Permanent ruric = harness.addToBattlefieldAndReturn(player1, new RuricTharBiomagus());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.castInstant(player1, 0, ruric.getId());

        assertThat(gd.stack).hasSize(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore - 1);
    }
}
