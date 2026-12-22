package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BurstOfEnergy;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Anthroplasm.class, BurstOfEnergy.class})
class AnthroplasmTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters")
    void entersWithTwoCounters() {
        prepareMainPhase();
        harness.setHand(player1, List.of(new Anthroplasm()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findAnthroplasm(player1).getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Paid X replaces all +1/+1 counters with X counters")
    void replacesCountersWithPaidX() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 3, null, null);
        harness.passBothPriorities();

        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Activation removes only +1/+1 counters")
    void removesOnlyPlusOneCounters() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        anthroplasm.setCounterCount(CounterType.CHARGE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(anthroplasm.getCounterCount(CounterType.CHARGE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Activation taps Anthroplasm")
    void activationTapsAnthroplasm() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 1, null, null);

        assertThat(anthroplasm.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot activate while tapped")
    void cannotActivateWhileTapped() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        anthroplasm.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Choosing zero removes all counters and Anthroplasm dies after resolution")
    void zeroCountersCausesDeathAfterResolution() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 0, null, null);

        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Anthroplasm");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Anthroplasm");
        harness.assertInGraveyard(player1, "Anthroplasm");
    }

    @Test
    @DisplayName("Counters are removed on resolution rather than as an activation cost")
    void countersRemainUntilResolution() {
        Permanent anthroplasm = addReadyAnthroplasm(5);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 3, null, null);

        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);

        harness.passBothPriorities();

        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        harness.assertOnBattlefield(player1, "Anthroplasm");
        harness.assertNotInGraveyard(player1, "Anthroplasm");
    }

    @Test
    @DisplayName("Summoning sickness prevents paying the tap cost")
    void cannotActivateWhileSummoningSick() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        anthroplasm.setSummoningSick(true);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(anthroplasm.isTapped()).isFalse();
        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Dies after resolution when X is no greater than the damage already marked on it")
    void diesWhenMarkedDamageIsLethalForNewCounters() {
        Permanent anthroplasm = addReadyAnthroplasm(3);
        anthroplasm.setMarkedDamage(2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, 2, null, null);
        harness.assertOnBattlefield(player1, "Anthroplasm");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Anthroplasm");
        harness.assertInGraveyard(player1, "Anthroplasm");
    }

    @Test
    @DisplayName("Two activations on the stack each replace the counters with their own X, last in first out")
    void stackedActivationsUseTheirOwnX() {
        Permanent anthroplasm = addReadyAnthroplasm(2);
        harness.setHand(player1, List.of(new BurstOfEnergy()));
        prepareMainPhase();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, 3, null, null);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, anthroplasm.getId());
        harness.passBothPriorities();
        assertThat(anthroplasm.isTapped()).isFalse();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, 1, null, null);

        harness.passBothPriorities();
        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.passBothPriorities();
        assertThat(anthroplasm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        harness.assertOnBattlefield(player1, "Anthroplasm");
    }

    private Permanent addReadyAnthroplasm(int counters) {
        Permanent anthroplasm = addCreatureReady(player1, new Anthroplasm());
        anthroplasm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        return anthroplasm;
    }

    private Permanent findAnthroplasm(Player player) {
        return findPermanent(player, "Anthroplasm");
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
