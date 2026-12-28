package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.w.WallOfWood;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BatteringRam.class, GiantSpider.class, WallOfWood.class, BalduvianWarlord.class})
class BatteringRamTest extends BaseCardTest {

    @Test
    @DisplayName("At the beginning of your combat, Battering Ram gains banding")
    void gainsBandingAtBeginningOfCombat() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, ram, Keyword.BANDING)).isTrue();
    }

    @Test
    @DisplayName("Battering Ram does not gain banding during its opponent's combat")
    void doesNotGainBandingOnOpponentsTurn() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, ram, Keyword.BANDING)).isFalse();
    }

    @Test
    @DisplayName("Battering Ram's banding grant expires at end of combat")
    void bandingExpiresAtEndOfCombat() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, ram, Keyword.BANDING)).isTrue();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, ram, Keyword.BANDING)).isFalse();
    }

    @Test
    @DisplayName("When Battering Ram becomes blocked by a Wall, that Wall is scheduled for end-of-combat destruction")
    void becomesBlockedByWallSchedulesDestruction() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            prepareDeclareBlockers();
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

            assertThat(gd.stack).anyMatch(se ->
                    se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                            && ram.getId().equals(se.getSourcePermanentId())
                            && se.getTargetId().equals(wall.getId()));

            harness.passBothPriorities();
            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                    .anyMatch(a -> a.watchedPermanentId().equals(wall.getId()));
        });
    }

    @Test
    @DisplayName("A blocking Wall is destroyed at end of combat")
    void blockingWallDestroyedAtEndOfCombat() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(wall);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(wall.getCard());
    }

    @Test
    @DisplayName("End-of-combat Wall destruction uses the stack and allows a response")
    void wallSurvivesUntilDelayedDestructionTriggerResolves() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player1, TurnStep.END_OF_COMBAT);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(wall);
        assertThat(gd.stack).anyMatch(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY);

        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(wall);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(wall.getCard());
    }

    @Test
    @DisplayName("Removing Battering Ram before its block trigger resolves does not save the Wall")
    void wallIsDestroyedEvenIfRamLeavesBeforeTriggerResolves() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, ram);
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(wall);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(wall.getCard());
    }

    @Test
    @DisplayName("When Battering Ram becomes blocked by a non-Wall creature, nothing is scheduled for destruction")
    void becomesBlockedByNonWallSchedulesNothing() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        addCreatureReady(player2, new GiantSpider()); // not a Wall

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();
    }

    @Test
    @DisplayName("A non-Wall blocker does not create Battering Ram's destruction trigger")
    void nonWallBlockerDoesNotTriggerDestruction() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent spider = addCreatureReady(player2, new GiantSpider());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack)
                .noneMatch(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && ram.getId().equals(se.getSourcePermanentId())
                        && spider.getId().equals(se.getTargetId()));
    }

    @Test
    @DisplayName("A Wall that loses its Wall subtype after blocking is still destroyed at end of combat")
    void wallConditionIsCheckedWhenItBecomesABlocker() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            prepareDeclareBlockers();
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

            TestCards.mutableCard(wall).setSubtypes(List.of());
            harness.passBothPriorities();

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                    .anyMatch(a -> a.watchedPermanentId().equals(wall.getId()));
        });
    }

    @Test
    @DisplayName("Battering Ram creates one destruction trigger for each blocking Wall")
    void createsOneTriggerPerWallBlocker() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        ram.setAttacking(true);
        Permanent firstWall = addCreatureReady(player2, new WallOfWood());
        Permanent secondWall = addCreatureReady(player2, new WallOfWood());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            prepareDeclareBlockers();
            gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(0, 0),
                    new BlockerAssignment(1, 0)));

            assertThat(gd.stack.stream()
                    .filter(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                    .filter(se -> ram.getId().equals(se.getSourcePermanentId())))
                    .hasSize(2);

            resolveAllTriggers();

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                    .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                    .containsExactlyInAnyOrder(firstWall.getId(), secondWall.getId());
        });
    }

    @Test
    @DisplayName("A Wall that blocks another member of Battering Ram's band is scheduled for destruction")
    void wallBlockingBandmateTriggersDestruction() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        Permanent bandmate = addCreatureReady(player1, new GiantSpider());
        Permanent wall = addCreatureReady(player2, new WallOfWood());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            attackWithRamBandedWithSecondCreature(List.of(0, 1));
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));

            assertThat(wall.getBlockingTargetIds()).containsExactlyInAnyOrder(ram.getId(), bandmate.getId());
            resolveAllTriggers();

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                    .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                    .containsExactly(wall.getId());
        });
    }

    @Test
    @DisplayName("An effect that makes a Wall block another member of Battering Ram's band also makes it block the Ram")
    void effectMakingWallBlockBandmateTriggersDestruction() {
        Permanent ram = addCreatureReady(player1, new BatteringRam());
        Permanent bandmate = addCreatureReady(player1, new GiantSpider());
        addCreatureReady(player1, new GiantSpider());
        Permanent wall = addCreatureReady(player2, new WallOfWood());
        addCreatureReady(player2, new BalduvianWarlord());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            attackWithRamBandedWithSecondCreature(List.of(0, 1, 2));
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 2)));
            harness.clearPriorityPassed();

            harness.activateAbility(player2, 1, null, wall.getId());
            harness.passBothPriorities();
            harness.handlePermanentChosen(player2, bandmate.getId());

            // CR 702.22h: the rest of the band becomes blocked by the same creature.
            assertThat(wall.getBlockingTargetIds()).containsExactlyInAnyOrder(ram.getId(), bandmate.getId());
            resolveAllTriggers();

            assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                    .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                    .containsExactly(wall.getId());
        });
    }

    /** Lets the Ram at index 0 gain banding, then attacks with it and the creature at index 1 in one band. */
    private void attackWithRamBandedWithSecondCreature(List<Integer> attackerIndices) {
        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.inMutationScope(() -> harness.getCombatAttackService()
                .declareAttackers(gd, player1, attackerIndices, null, List.of(List.of(0, 1))));
        prepareDeclareBlockers();
    }

}
