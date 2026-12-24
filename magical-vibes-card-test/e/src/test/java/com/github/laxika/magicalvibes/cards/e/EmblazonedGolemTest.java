package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ChiefEngineer;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EmblazonedGolem.class, BloodbraidElf.class})
class EmblazonedGolemTest extends BaseCardTest {

    @Test
    void entersWithoutCountersWhenNotKicked() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent golem = findPermanent(player1, "Emblazoned Golem");
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void entersWithKickerXPlusOneCounters() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        castWithKickerX(3);
        harness.passBothPriorities();

        Permanent golem = findPermanent(player1, "Emblazoned Golem");
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void entersWithFiveCountersWhenUsingEachColorOnce() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        castWithKickerX(5);
        harness.passBothPriorities();

        Permanent golem = findPermanent(player1, "Emblazoned Golem");
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void kickerXCannotUseColorlessMana() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> castWithKickerX(2))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    void kickerXCannotSpendTheSameColorTwice() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> castWithKickerX(2))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    void kickerPaymentUsesEachColorAtMostOnceEvenWhenOneColorHasExtraMana() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        castWithKickerX(2);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Emblazoned Golem")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    void zeroKickerIsLegalAndAddsNoCounters() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Emblazoned Golem")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void baseCostCanUseRepeatedColorsWhileKickerUsesDistinctColors() {
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);

        castWithKickerX(3);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Emblazoned Golem")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    private void castWithKickerX(int xValue) {
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(xValue).kicked(true).build());
    }

    @Test
    @DisplayName("Cast by cascade, its kicker's X is at most the colors its caster has, one mana of each")
    void cascadeCastBoundsXByDistinctColors() {
        harness.setLibrary(player1, List.of(new EmblazonedGolem()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.handleListChoice(player1, "Pay the kicker cost ({X})");
        // Only colored mana, no more than one of each color, pays X: white and blue.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                .isEqualTo(2);
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        Permanent golem = findPermanent(player1, "Emblazoned Golem");
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    @CardUsed({ChiefEngineer.class, GrizzlyBears.class})
    @DisplayName("A creature tapped for convoke pays for X without any mana being spent, the mana spent on X stays one of each color")
    void convokePaysForX() {
        harness.addToBattlefield(player1, new ChiefEngineer());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new EmblazonedGolem()));
        harness.addMana(player1, ManaColor.RED, 4);

        assertThatThrownBy(() -> castWithConvoke(3, bears)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        assertThat(bears.isTapped()).isFalse();

        castWithConvoke(2, bears);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(bears.isTapped()).isTrue();
        resolveAllTriggers();
        assertThat(findPermanent(player1, "Emblazoned Golem").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(2);
    }

    private void castWithConvoke(int xValue, Permanent creature) {
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(xValue).kicked(true)
                .convokeCreatureIds(List.of(creature.getId())).build());
    }
}
