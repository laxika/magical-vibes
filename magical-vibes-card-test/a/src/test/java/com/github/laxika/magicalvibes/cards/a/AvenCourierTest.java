package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({AvenCourier.class, GrizzlyBears.class})
class AvenCourierTest extends BaseCardTest {

    @Test
    @DisplayName("Counters on an opponent's permanents can't be chosen: nothing is put")
    void doesNothingWhenOnlyOpponentHasCounters() {
        Permanent courier = addCreatureReady(player1, new AvenCourier());
        Permanent opponent = addCreatureReady(player2, new AvenCourier());
        opponent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.handlePermanentChosen(player1, courier.getId());
            resolveAllTriggers();
        });

        assertThat(courier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Puts one counter of only the chosen kind among several on a permanent you control")
    void copiesExactlyOneChosenCounterWhenReferenceHasMultipleKinds() {
        Permanent courier = addCreatureReady(player1, new AvenCourier());
        Permanent reference = addCreatureReady(player1, new AvenCourier());
        reference.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        reference.setCounterCount(CounterType.CHARGE, 2);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, courier.getId());
        resolveAllTriggers();
        harness.handleListChoice(player1, "+1/+1 counters");

        assertThat(courier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(courier.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(reference.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(reference.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A kind only on the target itself is chosen and adds nothing, as the target already has one")
    void choosingAKindOnTheTargetItselfAddsNothing() {
        Permanent courier = addCreatureReady(player1, new AvenCourier());
        courier.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, courier.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(courier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The attack trigger targets only permanents you control")
    void attackTriggerOnlyTargetsControlledPermanents() {
        addCreatureReady(player1, new AvenCourier());
        Permanent ownPermanent = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentPermanent = addCreatureReady(player2, new GrizzlyBears());
        ownPermanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(ownPermanent.getId())
                .doesNotContain(opponentPermanent.getId());
    }

    @Test
    @DisplayName("A lone kind of counter among your permanents is chosen unasked and put on the target")
    void loneKindIsPutOnTheTarget() {
        Permanent courier = addCreatureReady(player1, new AvenCourier());
        Permanent reference = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        reference.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(reference.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(courier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Choosing a kind the target already has puts no counter on it")
    void doesNotAddCounterIfTargetAlreadyHasChosenKind() {
        addCreatureReady(player1, new AvenCourier());
        Permanent reference = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        reference.setCounterCount(CounterType.CHARGE, 1);
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();
        harness.handleListChoice(player1, "+1/+1 counters");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Offers the kinds of counter on every permanent you control and puts the chosen one")
    void offersTheKindsOnEveryPermanentYouControl() {
        addCreatureReady(player1, new AvenCourier());
        Permanent firstReference = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondReference = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());
        firstReference.setCounterCount(CounterType.CHARGE, 1);
        secondReference.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        opponent.setCounterCount(CounterType.SHIELD, 1);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("+1/+1 counters", "charge counters");
        harness.handleListChoice(player1, "charge counters");

        assertThat(target.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
