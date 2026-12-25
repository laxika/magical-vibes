package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.i.IntrepidTenderfoot;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GraftSurgeon.class, IntrepidTenderfoot.class})
class GraftSurgeonTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter")
    void entersWithCounter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new GraftSurgeon(), "{2}{W}");
        harness.passBothPriorities();

        Permanent surgeon = findPermanent(player1, "Graft Surgeon");
        assertThat(surgeon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("When it dies, puts all its counters on target creature you control")
    void deathMovesAllCounters() {
        Permanent recipient = addCreatureReady(player1, new IntrepidTenderfoot());
        Permanent surgeon = addCreatureReady(player1, new GraftSurgeon());
        surgeon.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        surgeon.setCounterCount(CounterType.CHARGE, 1);

        removeSurgeon(surgeon);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(recipient.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(recipient.getId()));
        harness.passBothPriorities();

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(recipient.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentCreature() {
        addCreatureReady(player1, new IntrepidTenderfoot());
        Permanent opponentCreature = addCreatureReady(player2, new IntrepidTenderfoot());
        Permanent surgeon = addCreatureReady(player1, new GraftSurgeon());
        surgeon.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        removeSurgeon(surgeon);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .doesNotContain(opponentCreature.getId());
    }

    @Test
    @DisplayName("The controller may choose no target")
    void mayChooseNoTarget() {
        Permanent recipient = addCreatureReady(player1, new IntrepidTenderfoot());
        Permanent surgeon = addCreatureReady(player1, new GraftSurgeon());
        surgeon.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        removeSurgeon(surgeon);

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void removeSurgeon(Permanent surgeon) {
        harness.inMutationScope(
                () -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, surgeon));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
