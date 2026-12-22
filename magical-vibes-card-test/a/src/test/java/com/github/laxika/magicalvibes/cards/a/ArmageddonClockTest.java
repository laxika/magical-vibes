package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameStatus;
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

@CardUsed({ArmageddonClock.class, GrizzlyBears.class, Shatter.class})
class ArmageddonClockTest extends BaseCardTest {

    @Test
    @DisplayName("Upkeep trigger puts a doom counter on Armageddon Clock")
    void upkeepTriggerAddsDoomCounter() {
        Permanent clock = addClock(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve PutCountersEffect.onSelf

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("Draw step deals damage equal to doom counters to each player")
    void drawStepDealsDamageToEachPlayer() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        advanceToDraw(player1);
        harness.passBothPriorities(); // resolve draw-step trigger

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("With no doom counters the draw step deals no damage")
    void drawStepWithoutCountersDealsNoDamage() {
        addClock(player1);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        advanceToDraw(player1);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Draw step trigger uses the last known doom counters after Armageddon Clock is destroyed in response")
    void drawStepUsesLastKnownCountersAfterClockLeaves() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        advanceToDraw(player1);

        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, clock.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(clock);
        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Controller may remove a doom counter during their own upkeep")
    void controllerRemovesCounterDuringOwnUpkeep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("Any player may remove a doom counter during another player's upkeep")
    void opponentRemovesCounterDuringControllerUpkeep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate the remove-counter ability outside an upkeep step")
    void cannotActivateOutsideUpkeep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("upkeep");
    }

    @Test
    @DisplayName("An opponent's upkeep doesn't put a doom counter on Armageddon Clock")
    void opponentsUpkeepDoesNotAddDoomCounter() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent's draw step deals no damage")
    void opponentsDrawStepDoesNotDealDamage() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        advanceToDraw(player2);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Controller may remove a doom counter during an opponent's upkeep")
    void controllerCanRemoveCounterDuringOpponentsUpkeep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("The remove-counter ability can be activated with no doom counters and does nothing")
    void removalCanBeActivatedWithoutDoomCounters() {
        Permanent clock = addClock(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isZero();
    }

    @Test
    @DisplayName("Removing a doom counter in response to the upkeep trigger doesn't stop the new counter")
    void removalInResponseToUpkeepTriggerDoesNotPreventNewCounter() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 1);
        advanceToUpkeep(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        assertThat(clock.getCounterCount(CounterType.DOOM)).isZero();
        harness.passBothPriorities();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("A player may remove several doom counters in one upkeep by paying for each")
    void opponentRemovesSeveralCountersInOneUpkeep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 8);

        harness.activateAbility(player2, 0, null, null);
        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent can't remove a doom counter in response to the draw step trigger")
    void opponentCannotRemoveCounterDuringDrawStep() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 2);
        advanceToDraw(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("upkeep");
        assertThat(clock.getCounterCount(CounterType.DOOM)).isEqualTo(2);
    }

    @Test
    @DisplayName("The game is a draw when the draw step damage is lethal to both players")
    void lethalDamageToBothPlayersIsADraw() {
        Permanent clock = addClock(player1);
        clock.setCounterCount(CounterType.DOOM, 3);
        harness.setLife(player1, 3);
        harness.setLife(player2, 3);

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isNull();
    }

    private Permanent addClock(Player owner) {
        return harness.addToBattlefieldAndReturn(owner, new ArmageddonClock());
    }

    private void advanceToDraw(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        gd.turnNumber = 2; // avoid first-turn draw skip / empty-library loss
        harness.setLibrary(activePlayer, List.of(new GrizzlyBears()));
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // UPKEEP -> DRAW fires draw-step trigger
    }
}
