package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({Aeromunculus.class, Unsummon.class})
class AeromunculusTest extends BaseCardTest {

    @Test
    @DisplayName("Adapt puts one +1/+1 counter on Aeromunculus")
    void adaptPutsOnePlusOneCounterOnAeromunculus() {
        Permanent aeromunculus = addAeromunculus();
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adapt can be activated with a +1/+1 counter already on it but adds none")
    void adaptCanBeActivatedWithPlusOneCounter() {
        Permanent aeromunculus = addAeromunculus();
        aeromunculus.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A +1/+1 counter gained before resolution stops adapt from adding another")
    void adaptChecksForCountersOnResolution() {
        Permanent aeromunculus = addAeromunculus();
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        aeromunculus.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two adapt activations on the stack together put only one counter")
    void stackedAdaptActivationsPutOnlyOneCounter() {
        Permanent aeromunculus = addAeromunculus();
        addAdaptMana();
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        resolveAllTriggers();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adapt adds a counter if the existing one is removed before resolution")
    void adaptPutsCounterIfExistingCounterIsRemovedBeforeResolution() {
        Permanent aeromunculus = addAeromunculus();
        aeromunculus.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        aeromunculus.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adapt can be activated while Aeromunculus is tapped and summoning sick")
    void adaptCanBeActivatedWhileTappedAndSummoningSick() {
        Permanent aeromunculus = harness.addToBattlefieldAndReturn(player1, new Aeromunculus());
        aeromunculus.setSummoningSick(true);
        aeromunculus.tap();
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(aeromunculus.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Aeromunculus can adapt again after losing its +1/+1 counter")
    void canAdaptAgainAfterLosingCounter() {
        Permanent aeromunculus = addAeromunculus();
        addAdaptMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        aeromunculus.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        addAdaptMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A -1/-1 counter does not stop Aeromunculus from adapting")
    void minusOneCounterDoesNotPreventAdapt() {
        Permanent aeromunculus = addAeromunculus();
        addAdaptMana();
        harness.activateAbility(player1, 0, null, null);
        aeromunculus.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);
        harness.passBothPriorities();

        // One +1/+1 counter and one -1/-1 counter then annihilate as a state-based action.
        assertThat(aeromunculus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(aeromunculus.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adapt puts no counter on another Aeromunculus when its source has left the battlefield")
    void adaptDoesNothingWhenSourceLeavesBattlefield() {
        Permanent source = addAeromunculus();
        Permanent other = addAeromunculus();
        harness.setHand(player1, List.of(new Unsummon()));
        addAdaptMana();

        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, source.getId());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Aeromunculus");
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(other);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Adapt cannot be activated without the green mana in its cost")
    void adaptRequiresGreenMana() {
        addAeromunculus();
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addAeromunculus() {
        return addCreatureReady(player1, new Aeromunculus());
    }

    private void addAdaptMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
