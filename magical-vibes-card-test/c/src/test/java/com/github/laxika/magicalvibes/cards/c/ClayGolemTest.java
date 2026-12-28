package com.github.laxika.magicalvibes.cards.c;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.cards.b.BrazenDwarf;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PixieGuide.class, ClayGolem.class, BrazenDwarf.class})
class ClayGolemTest extends BaseCardTest {

    @Test
    void rollsForCountersAndDestroysChosenPermanent() {
        harness.forceDieRolls(5);
        Permanent golem = addCreatureReady(player1, new ClayGolem());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(golem.isMonstrous()).isTrue();
        harness.assertInGraveyard(player2, "Clay Golem");
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    void canActivateAgainAfterBecomingMonstrousWithoutCountersOrAnotherTrigger() {
        harness.forceDieRolls(1, 1);
        Permanent golem = addCreatureReady(player1, new ClayGolem());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(golem.isMonstrous()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    void rollsAsAnActivationCostBeforeEitherPlayerCanRespond() {
        harness.forceDieRolls(8);
        Permanent golem = harness.addToBattlefieldAndReturn(player1, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);

        assertThat(harness.diceRolled()).containsExactly(8);
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(golem.isMonstrous()).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void onlyTheFirstResolvingActivationAddsCountersAndTriggersBerserk() {
        harness.forceDieRolls(8, 8);
        Permanent golem = harness.addToBattlefieldAndReturn(player1, new ClayGolem());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 12);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
        assertThat(golem.isMonstrous()).isTrue();
        harness.assertInGraveyard(player2, "Clay Golem");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    void berserkCanTargetTheGolemItself() {
        harness.forceDieRolls(3);
        Permanent golem = harness.addToBattlefieldAndReturn(player1, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, golem.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Clay Golem");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    void diceRollTriggerResolvesBeforeMonstrosity() {
        harness.forceDieRolls(4);
        Permanent golem = harness.addToBattlefieldAndReturn(player1, new ClayGolem());
        Permanent dwarf = harness.addToBattlefieldAndReturn(player1, new BrazenDwarf());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(golem.isMonstrous()).isFalse();
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.passBothPriorities();
        assertThat(golem.isMonstrous()).isTrue();
        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        harness.handlePermanentChosen(player1, dwarf.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Brazen Dwarf");
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("Pixie Guide adds one die to the d8 roll and the lower result is ignored")
    void pixieGuideAddsADieAndTheLowerIsIgnored() {
        harness.addToBattlefield(player1, new PixieGuide());
        harness.forceDieRolls(2, 5);
        Permanent golem = harness.addToBattlefieldAndReturn(player1, new ClayGolem());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbilityOfPermanent(player1, golem, 0, null, null);
        harness.passBothPriorities();

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
    }
}
