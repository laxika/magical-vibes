package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenOfEnduringHope.class, Unsummon.class})
class AvenOfEnduringHopeTest extends BaseCardTest {

    @Test
    @DisplayName("ETB: controller gains 3 life")
    void etbGainsThreeLife() {
        harness.setHand(player1, List.of(new AvenOfEnduringHope()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // resolve creature spell — ETB trigger goes on stack
        harness.passBothPriorities(); // resolve ETB trigger

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Entering without being cast gains life for the entering creature's controller on resolution")
    void enteringWithoutCastingGainsLifeForControllerOnResolution() {
        harness.enterBattlefieldAndReturn(player2, new AvenOfEnduringHope());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 23);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controller still gains 3 life when the creature is returned to hand in response to the trigger")
    void gainsLifeWhenSourceLeavesBeforeResolution() {
        Permanent aven = harness.enterBattlefieldAndReturn(player1, new AvenOfEnduringHope());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, aven.getId());

        harness.assertNotOnBattlefield(player1, "Aven of Enduring Hope");
        harness.assertInHand(player1, "Aven of Enduring Hope");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }
}
