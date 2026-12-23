package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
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

@CardUsed({MarathWillOfTheWild.class, GrizzlyBears.class, InvasionOfZendikar.class})
class MarathWillOfTheWildTest extends BaseCardTest {

    @Test
    void entersWithCountersEqualToManaSpentToCast() {
        harness.setHand(player1, List.of(new MarathWillOfTheWild()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Marath, Will of the Wild")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    void putsXCountersOnTargetCreature() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 2, bears.getId());
        harness.passBothPriorities();

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void dealsXDamageToAnyTarget() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, 2, player2.getId());
        harness.passBothPriorities();

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    void createsXByXElementalToken() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 2, 2, null);
        harness.passBothPriorities();

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        Permanent token = findPermanent(player1, "Elemental");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    void cannotChooseZeroForX() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, 0, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotRemoveMoreCountersThanMarathHas() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, 3, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void enteringWithoutBeingCastGivesNoCountersAndMarathDies() {
        Permanent marath = harness.enterBattlefieldAndReturn(player1, new MarathWillOfTheWild());
        harness.runStateBasedActions();

        assertThat(marath.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertNotOnBattlefield(player1, "Marath, Will of the Wild");
        harness.assertInGraveyard(player1, "Marath, Will of the Wild");
    }

    @Test
    void removingLastCounterDoesNotPreventTokenCreation() {
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 2, 1, null);

        harness.assertNotOnBattlefield(player1, "Marath, Will of the Wild");
        harness.assertInGraveyard(player1, "Marath, Will of the Wild");
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Elemental")).isEqualTo(1);
        Permanent token = findPermanent(player1, "Elemental");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can deal its damage to a battle")
    void dealsDamageToABattle() {
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfZendikar());
        battle.setCounterCount(CounterType.DEFENSE, 5);
        Permanent marath = addCreatureReady(player1, new MarathWillOfTheWild());
        marath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, 2, battle.getId());
        harness.passBothPriorities();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(3);
    }
}
