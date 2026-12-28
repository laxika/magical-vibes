package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(ComponentPouch.class)
class ComponentPouchTest extends BaseCardTest {

    @Test
    void lowRollAddsOneComponentCounter() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        harness.forceDieRolls(9);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isEqualTo(1);
    }

    @Test
    void highRollAddsTwoComponentCounters() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        harness.forceDieRolls(10);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isEqualTo(2);
    }

    @Test
    void removingAComponentCounterAddsTwoDifferentColorsOfMana() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        pouch.setCounterCount(CounterType.COMPONENT, 1);
        GameData gameData = harness.getGameData();

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gameData.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, ManaColor.RED.name());
        harness.handleListChoice(player1, ManaColor.BLUE.name());

        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isZero();
        assertThat(gameData.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gameData.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    void manaAbilityRequiresAComponentCounter() {
        harness.addToBattlefield(player1, new ComponentPouch());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void naturalTwentyAddsTwoCountersToExistingCounters() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        pouch.setCounterCount(CounterType.COMPONENT, 3);
        harness.forceDieRolls(20);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isEqualTo(5);
    }

    @Test
    void rollingTapsThePouchAsAnActivationCost() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        harness.forceDieRolls(1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(pouch.isTapped()).isTrue();
        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isZero();
        harness.passBothPriorities();
        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isEqualTo(1);
    }

    @Test
    void tappedPouchCannotActivateTheRollAbility() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        pouch.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void manaAbilityRejectsChoosingTheSameColorTwice() {
        Permanent pouch = harness.addToBattlefieldAndReturn(player1, new ComponentPouch());
        pouch.setCounterCount(CounterType.COMPONENT, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(pouch.isTapped()).isTrue();
        assertThat(pouch.getCounterCount(CounterType.COMPONENT)).isEqualTo(1);
        assertThat(harness.getGameData().stack).isEmpty();
        harness.handleListChoice(player1, ManaColor.GREEN.name());

        assertThatThrownBy(() -> harness.handleListChoice(player1, ManaColor.GREEN.name()))
                .isInstanceOf(IllegalArgumentException.class);

        harness.handleListChoice(player1, ManaColor.WHITE.name());
        assertThat(harness.getGameData().playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(harness.getGameData().playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }
}
