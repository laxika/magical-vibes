package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(Chronatog.class)
class ChronatogTest extends BaseCardTest {

    @Test
    @DisplayName("Ability gives +3/+3 until end of turn")
    void pumpsUntilEndOfTurn() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chronatog)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chronatog)).isEqualTo(5);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chronatog)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, chronatog)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ability queues a skip of the controller's next turn")
    void queuesSkipNextTurn() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isEqualTo(0);
    }

    @Test
    @DisplayName("Queued skip causes the controller's next turn to be skipped")
    void skipsNextTurn() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        // End player1's turn → player2's turn begins normally.
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);

        // End player2's turn → player1 would act but is skipped, so player2 acts again.
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot activate more than once each turn")
    void onlyOncePerTurn() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        harness.clearPriorityPassed();
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(chronatog), null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Once-per-turn restriction resets when the controller gets a later turn")
    void canActivateAgainAfterSkippedTurn() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        // Player 1's next turn is skipped; the following turn is theirs again.
        advanceTurn(player2);
        advanceTurn(player2);
        advanceTurn(player1);
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chronatog)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chronatog)).isEqualTo(5);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activation limit applies before the ability resolves")
    void cannotActivateAgainWhileAbilityIsOnStack() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(chronatog), null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).hasSize(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chronatog)).isEqualTo(4);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can activate again on the opponent's turn and skip two future turns")
    void activationResetsOnOpponentsTurnAndSkipsAccumulate() {
        Permanent chronatog = addCreatureReady(player1, new Chronatog());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();
        advanceTurn(player2);

        harness.activateAbility(player1, battlefieldIndex(chronatog), null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chronatog)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chronatog)).isEqualTo(5);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(2);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();

        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
        advanceTurn(player1);
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Two Chronatogs have independent activation limits and boost only themselves")
    void eachChronatogCanActivateOnce() {
        Permanent first = addCreatureReady(player1, new Chronatog());
        Permanent second = addCreatureReady(player1, new Chronatog());

        harness.activateAbility(player1, battlefieldIndex(first), null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(1);

        harness.activateAbility(player1, battlefieldIndex(second), null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(5);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(2);
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private void advanceTurn(Player expectedActivePlayer) {
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(expectedActivePlayer, TurnStep.PRECOMBAT_MAIN);
    }
}
