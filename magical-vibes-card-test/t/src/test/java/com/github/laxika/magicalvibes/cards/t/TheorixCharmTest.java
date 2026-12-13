package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({TheorixCharm.class, GiantGrowth.class, GrizzlyBears.class, HillGiant.class})
class TheorixCharmTest extends BaseCardTest {

    private void giveCharm() {
        harness.setHand(player1, List.of(new TheorixCharm()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
    }

    @Test
    @DisplayName("Counter mode counters a noncreature spell whose controller can't pay {2}")
    void counterModeCountersWhenUnpaid() {
        GiantGrowth growth = new GiantGrowth();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(growth));
        harness.addMana(player2, ManaColor.GREEN, 1);
        giveCharm();

        harness.castInstant(player2, 0, bears.getId());
        harness.passPriority(player2);
        harness.castModalInstant(player1, 0, 0, List.of(growth.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Giant Growth");
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Counter mode leaves the spell on the stack when its controller pays {2}")
    void counterModeFailsWhenPaid() {
        GiantGrowth growth = new GiantGrowth();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(growth));
        harness.addMana(player2, ManaColor.GREEN, 3);
        giveCharm();

        harness.castInstant(player2, 0, bears.getId());
        harness.passPriority(player2);
        harness.castModalInstant(player1, 0, 0, List.of(growth.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(5);
    }

    @Test
    @DisplayName("Counter mode can't target a creature spell")
    void counterModeRejectsCreatureSpell() {
        GrizzlyBears creatureSpell = new GrizzlyBears();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(creatureSpell));
        harness.addMana(player2, ManaColor.GREEN, 2);
        giveCharm();

        harness.castCreature(player2, 0);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 0, List.of(creatureSpell.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("-2/-2 mode kills a 2/2 creature")
    void shrinkModeKillsTwoTwo() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        giveCharm();

        harness.castModalInstant(player1, 0, 1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("-2/-2 mode wears off at end of turn")
    void shrinkModeWearsOff() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        giveCharm();

        harness.castModalInstant(player1, 0, 1, List.of(giant.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, giant)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(3);
    }

    @Test
    @DisplayName("Mill mode mills three cards then draws the fourth")
    void millModeMillsThenDraws() {
        Card a = new GrizzlyBears();
        Card b = new GrizzlyBears();
        Card c = new GrizzlyBears();
        Card d = new HillGiant();
        Card e = new HillGiant();
        harness.setLibrary(player1, List.of(a, b, c, d, e));
        giveCharm();

        harness.castModalInstant(player1, 0, 2, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(a, b, c);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(d);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(e);
    }
}
