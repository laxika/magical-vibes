package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GenerousPatron;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WindingConstrictor;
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

@CardUsed({AethericAmplifier.class, AllWillBeOne.class, DoublingSeason.class, GenerousPatron.class, GrizzlyBears.class,
        WindingConstrictor.class})
class AethericAmplifierTest extends BaseCardTest {

    @Test
    @DisplayName("Taps for one mana of the chosen color without using the stack")
    void tapsForOneManaOfChosenColor() {
        Permanent amplifier = addReadyAmplifier();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(amplifier.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doubles each kind of counter on target permanent")
    void doublesEachKindOfCounterOnTargetPermanent() {
        Permanent amplifier = addReadyAmplifier();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        target.setCounterCount(CounterType.CHARGE, 3);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(target.getCounterCount(CounterType.CHARGE)).isEqualTo(6);
        assertThat(amplifier.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The permanent mode doubles neither other permanents' counters nor the controller's")
    void permanentModeAffectsOnlyTheTarget() {
        addReadyAmplifier();
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        other.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.playerEnergyCounters.put(player1.getId(), 3);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Can target a permanent without counters, which gets none")
    void targetWithoutCountersGetsNone() {
        addReadyAmplifier();
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new WindingConstrictor());
        addFourMana();

        harness.activateAbility(player1, 0, 1, 0, target.getId());
        harness.passBothPriorities();

        for (CounterType type : List.of(CounterType.PLUS_ONE_PLUS_ONE, CounterType.CHARGE)) {
            assertThat(target.getCounterCount(type)).isZero();
        }
    }

    @Test
    @DisplayName("Doubles each kind of counter its controller has")
    void doublesEachKindOfCounterTheControllerHas() {
        addReadyAmplifier();
        gd.playerPoisonCounters.put(player1.getId(), 2);
        gd.playerEnergyCounters.put(player1.getId(), 3);
        gd.playerRadCounters.put(player1.getId(), 1);
        gd.playerSparkCounters.put(player1.getId(), 4);
        gd.playerExperienceCounters.put(player1.getId(), 5);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 1, null);
        harness.passBothPriorities();

        assertThat(gd.playerPoisonCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(6);
        assertThat(gd.playerRadCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerSparkCounters.get(player1.getId())).isEqualTo(8);
        assertThat(gd.playerExperienceCounters.get(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("The player mode doubles neither an opponent's counters nor those on permanents")
    void playerModeAffectsOnlyItsController() {
        addReadyAmplifier();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.playerEnergyCounters.put(player1.getId(), 1);
        gd.playerPoisonCounters.put(player2.getId(), 3);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 1, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(3);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Winding Constrictor adds one to each kind of counter doubled on its controller")
    void windingConstrictorAddsToEachKindOnPlayer() {
        addReadyAmplifier();
        harness.addToBattlefield(player1, new WindingConstrictor());
        gd.playerPoisonCounters.put(player1.getId(), 2);
        gd.playerEnergyCounters.put(player1.getId(), 3);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 1, null);
        harness.passBothPriorities();

        assertThat(gd.playerPoisonCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(7);
        assertThat(gd.playerRadCounters.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Doubling several kinds of counters on one creature triggers Generous Patron only once")
    void doublingSeveralKindsIsOnePlacementEvent() {
        addReadyAmplifier();
        harness.addToBattlefield(player1, new GenerousPatron());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        target.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        addFourMana();

        harness.activateAbility(player1, 0, 1, 0, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(target.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The target's controller chooses the order of Doubling Season and Winding Constrictor")
    void targetsControllerChoosesReplacementOrder() {
        addReadyAmplifier();
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new WindingConstrictor());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        // The options are numbered in battlefield order: Winding Constrictor is the second.
        harness.handleListChoice(player1, "2");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doubling several kinds of counters you have triggers All Will Be One once with their total")
    void doublingYourCountersIsOnePlacementEvent() {
        addReadyAmplifier();
        harness.addToBattlefield(player1, new AllWillBeOne());
        gd.playerPoisonCounters.put(player1.getId(), 2);
        gd.playerEnergyCounters.put(player1.getId(), 3);
        addFourMana();

        harness.activateAbility(player1, 0, 1, 1, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        resolveAllTriggers();

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("The permanent mode can't target a player")
    void permanentModeRejectsAPlayerTarget() {
        addReadyAmplifier();
        addFourMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The doubling ability can't be activated outside a main phase")
    void doublingAbilityRequiresSorceryTiming() {
        Permanent amplifier = addReadyAmplifier();
        gd.playerEnergyCounters.put(player1.getId(), 1);
        addFourMana();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, 1, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(amplifier.isTapped()).isFalse();
    }

    private Permanent addReadyAmplifier() {
        Permanent amplifier = harness.addToBattlefieldAndReturn(player1, new AethericAmplifier());
        amplifier.setSummoningSick(false);
        return amplifier;
    }

    private void addFourMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
