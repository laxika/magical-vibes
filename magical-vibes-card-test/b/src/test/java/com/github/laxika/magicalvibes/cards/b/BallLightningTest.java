package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BallLightning.class, RuneclawBear.class})
class BallLightningTest extends BaseCardTest {

    @Test
    @DisplayName("Can attack immediately due to haste and deals 6 damage")
    void canAttackImmediatelyAndDealsSixDamage() {
        harness.setLife(player2, 20);

        Permanent ballLightning = harness.addToBattlefieldAndReturn(player1, new BallLightning());
        ballLightning.setSummoningSick(true);

        declareAttackers(player1, List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Trample assigns excess combat damage to defending player")
    void trampleAssignsExcessDamageToDefendingPlayer() {
        harness.setLife(player2, 20);

        Permanent ballLightning = addCreatureReady(player1, new BallLightning());
        ballLightning.setAttacking(true);

        Permanent bears = addCreatureReady(player2, new RuneclawBear());

        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        // 6/1 trample blocked by 2/2 → assign lethal (2) to blocker, excess (4) to player
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                bears.getId(), 2,
                player2.getId(), 4
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player1, "Ball Lightning");
        harness.assertInGraveyard(player2, "Runeclaw Bear");
    }

    @Test
    @DisplayName("Sacrifices itself at end step")
    void sacrificesItselfAtEndStep() {
        Permanent ballLightning = harness.addToBattlefieldAndReturn(player1, new BallLightning());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        StackEntry trigger = gd.stack.getFirst();
        assertThat(trigger.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(trigger.getCard().getName()).isEqualTo("Ball Lightning");
        assertThat(trigger.getSourcePermanentId()).isEqualTo(ballLightning.getId());

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ball Lightning");
        harness.assertInGraveyard(player1, "Ball Lightning");
    }

    @Test
    @DisplayName("Sacrifices itself at the beginning of an opponent's end step")
    void sacrificesItselfAtBeginningOfOpponentsEndStep() {
        Permanent ballLightning = addCreatureReady(player1, new BallLightning());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getSourcePermanentId()).isEqualTo(ballLightning.getId());

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ball Lightning");
        harness.assertInGraveyard(player1, "Ball Lightning");
    }

    @Test
    @DisplayName("Casting requires RRR mana")
    void castingRequiresTripleRed() {
        harness.castFromHand(player1, new BallLightning(), "{R}{R}{R}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Ball Lightning");
    }

    @Test
    @DisplayName("Cannot be cast with only two red mana")
    void cannotBeCastWithOnlyTwoRedMana() {
        harness.setHand(player1, List.of(new BallLightning()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Sacrifices itself at the beginning of the opponent's end step")
    void sacrificesItselfAtOpponentsEndStep() {
        harness.addToBattlefieldAndReturn(player1, new BallLightning());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ball Lightning");
        harness.assertInGraveyard(player1, "Ball Lightning");
    }

    @Test
    @DisplayName("End-step trigger sacrifices only its source, not a copy entering later")
    void endStepTriggerDoesNotSacrificeCopyEnteringLater() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new BallLightning());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getSourcePermanentId()).isEqualTo(original.getId());

        Permanent lateArrival = harness.enterBattlefieldAndReturn(player1, new BallLightning());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId).containsExactly(lateArrival.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(original.getCard());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each player's Ball Lightning is sacrificed in the same end step")
    void sacrificesBothPlayersBallLightningsAtEndStep() {
        harness.addToBattlefield(player1, new BallLightning());
        harness.addToBattlefield(player2, new BallLightning());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(2);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Ball Lightning");
        harness.assertNotOnBattlefield(player2, "Ball Lightning");
        harness.assertInGraveyard(player1, "Ball Lightning");
        harness.assertInGraveyard(player2, "Ball Lightning");
    }
}
