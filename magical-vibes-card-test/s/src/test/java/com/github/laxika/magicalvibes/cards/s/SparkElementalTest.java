package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({SparkElemental.class, GrizzlyBears.class, Unsummon.class})
class SparkElementalTest extends BaseCardTest {

    

    @Test
    @DisplayName("Casting puts it on the stack as CREATURE_SPELL")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new SparkElemental(), "{R}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new SparkElemental()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Can attack immediately due to haste")
    void canAttackImmediatelyDueToHaste() {
        harness.setLife(player2, 20);

        Permanent spark = addCreatureReady(player1, new SparkElemental());
        spark.setSummoningSick(true);
        declareAttackers(List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Trample assigns excess combat damage to defending player")
    void trampleAssignsExcessDamageToDefendingPlayer() {
        harness.setLife(player2, 20);

        addCreatureReady(player1, new SparkElemental());

        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        // 3/1 trample blocked by 2/2 → assign lethal to blocker, excess to player
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                bears.getId(), 2,
                player2.getId(), 1
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        harness.assertInGraveyard(player1, "Spark Elemental");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Triggers at end step and sacrifices itself on resolution")
    void triggersAtEndStepAndSacrificesItself() {
        Permanent spark = addCreatureReady(player1, new SparkElemental());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        StackEntry trigger = gd.stack.getFirst();
        assertThat(trigger.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(trigger.getSourcePermanentId()).isEqualTo(spark.getId());

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Spark Elemental");
        harness.assertInGraveyard(player1, "Spark Elemental");
    }

    @Test
    @DisplayName("Triggers at the beginning of an opponent's end step")
    void triggersAtOpponentsEndStep() {
        Permanent spark = addCreatureReady(player1, new SparkElemental());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getSourcePermanentId()).isEqualTo(spark.getId());

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Spark Elemental");
        harness.assertInGraveyard(player1, "Spark Elemental");
    }

    @Test
    @DisplayName("Each copy sacrifices only itself, leaving unrelated creatures alone")
    void eachCopySacrificesOnlyItself() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new SparkElemental());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new SparkElemental());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).extracting(StackEntry::getSourcePermanentId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Spark Elemental");
        harness.assertNotOnBattlefield(player2, "Spark Elemental");
        harness.assertInGraveyard(player1, "Spark Elemental");
        harness.assertInGraveyard(player2, "Spark Elemental");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Entering after the end step begins waits until the next end step")
    void enteringDuringEndStepWaitsUntilNextEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        harness.enterBattlefieldAndReturn(player1, new SparkElemental());

        assertThat(gd.stack).isEmpty();
        harness.withAutoStop(TurnStep.UPKEEP, harness::passBothPriorities);
        harness.assertOnBattlefield(player1, "Spark Elemental");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Spark Elemental");
        harness.assertInGraveyard(player1, "Spark Elemental");
    }

    @Test
    @DisplayName("A sacrifice trigger does not affect a new copy after its source is bounced")
    void bouncedSourceDoesNotSacrificeNewCopy() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new SparkElemental());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player1, 0, original.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).contains(original.getCard());
        Permanent replacement = harness.enterBattlefieldAndReturn(player1, new SparkElemental());

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(replacement);
        assertThat(gd.playerHands.get(player1.getId())).contains(original.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card instanceof SparkElemental);
    }
}

