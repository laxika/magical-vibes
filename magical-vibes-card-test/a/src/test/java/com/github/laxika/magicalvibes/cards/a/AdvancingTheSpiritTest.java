package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.q.QuicksilverBrashBlur;
import com.github.laxika.magicalvibes.cards.s.StatureSizeShifter;
import com.github.laxika.magicalvibes.cards.u.UltronDrone;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({AdvancingTheSpirit.class, QuicksilverBrashBlur.class, AerialDoombot.class,
        UltronDrone.class, StatureSizeShifter.class})
class AdvancingTheSpiritTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card when it enters")
    void drawsACardWhenItEnters() {
        Card drawnCard = new QuicksilverBrashBlur();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawnCard));

        harness.enterBattlefieldAndReturn(player1, new AdvancingTheSpirit());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("Only the first power-up ability of each of your turns is free")
    void makesTheFirstPowerUpActivationFreeAndOnlyThatActivation() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent firstQuicksilver = addCreatureReady(player1, new QuicksilverBrashBlur());
        Permanent secondCreature = addCreatureReady(player1, new AerialDoombot());
        Permanent thirdCreature = addCreatureReady(player1, new UltronDrone());

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(firstQuicksilver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);

        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 2, null, null);
        harness.passBothPriorities();

        assertThat(secondCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new QuicksilverBrashBlur()));
        harness.setLibrary(player2, List.of(new QuicksilverBrashBlur()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 3, null, null);
        harness.passBothPriorities();

        assertThat(thirdCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A power-up ability activated during an opponent's turn costs its full cost")
    void doesNotMakePowerUpFreeDuringAnOpponentsTurn() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent creature = addCreatureReady(player1, new AerialDoombot());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("An opponent's power-up ability isn't free and doesn't use up your free activation")
    void opponentsPowerUpIsNeitherFreeNorCounted() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent ownCreature = addCreatureReady(player1, new AerialDoombot());
        Permanent opposingCreature = addCreatureReady(player2, new UltronDrone());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 6);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(opposingCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A power-up ability activated before the enchantment entered was the first of the turn")
    void countsPowerUpActivatedBeforeTheEnchantmentEntered() {
        Permanent firstCreature = addCreatureReady(player1, new AerialDoombot());
        Permanent secondCreature = addCreatureReady(player1, new UltronDrone());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new QuicksilverBrashBlur()));
        harness.enterBattlefieldAndReturn(player1, new AdvancingTheSpirit());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(firstCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(secondCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Two copies don't make the second power-up ability of the turn free")
    void multipleCopiesDoNotMakeTheSecondPowerUpFree() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent firstCreature = addCreatureReady(player1, new AerialDoombot());
        Permanent secondCreature = addCreatureReady(player1, new UltronDrone());

        harness.activateAbility(player1, 2, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 3, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 3, null, null);
        harness.passBothPriorities();

        assertThat(firstCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(secondCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("X can't be more than 0 for a power-up ability activated without mana for {0}")
    void cannotChooseNonzeroXForFree() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent stature = addCreatureReady(player1, new StatureSizeShifter());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(stature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can pay the full power-up cost instead of {0} to choose a nonzero X")
    void canPayFullCostToChooseNonzeroX() {
        harness.addToBattlefield(player1, new AdvancingTheSpirit());
        Permanent stature = addCreatureReady(player1, new StatureSizeShifter());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 1, 3, null);
        harness.passBothPriorities();

        assertThat(stature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
