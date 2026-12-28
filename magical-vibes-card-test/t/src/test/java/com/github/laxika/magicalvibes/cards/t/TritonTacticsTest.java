package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.w.WordOfUndoing;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TritonTactics.class, GrizzlyBears.class, GiantSpider.class, Mountain.class, WordOfUndoing.class})
class TritonTacticsTest extends BaseCardTest {

    @Test
    @DisplayName("Up to two target creatures get +0/+3 and untap")
    void boostsAndUntapsBothTargets() {
        Permanent first = addTappedCreature(player2);
        Permanent second = addTappedCreature(player2);

        castTritonTactics(List.of(first.getId(), second.getId()));

        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, first)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, first)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, second)).isEqualTo(3);
    }

    @Test
    @DisplayName("At the next end of combat, creatures blocked by the targets are tapped and skip untap")
    void tapsAndLocksCreaturesBlockedByTargets() {
        Permanent targetBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);

        castTritonTactics(List.of(targetBlocker.getId()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        advanceThroughEndOfCombat();

        assertThat(attacker.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, attacker.getId())).isEqualTo(1);
        assertThat(targetBlocker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The delayed effect tracks both chosen creatures")
    void tracksBothChosenCreatures() {
        Permanent firstTarget = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondTarget = addCreatureReady(player2, new GrizzlyBears());
        Permanent firstAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondAttacker = addCreatureReady(player1, new GrizzlyBears());
        firstAttacker.setAttacking(true);
        secondAttacker.setAttacking(true);

        castTritonTactics(List.of(firstTarget.getId(), secondTarget.getId()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)
        ));

        advanceThroughEndOfCombat();

        assertThat(firstAttacker.isTapped()).isTrue();
        assertThat(secondAttacker.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, firstAttacker.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, secondAttacker.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Targeting an attacker does not affect creatures blocking it")
    void affectsOnlyCreaturesBlockedByTargets() {
        Permanent targetAttacker = addCreatureReady(player1, new GiantSpider());
        Permanent blocker = addCreatureReady(player2, new GiantSpider());
        targetAttacker.setAttacking(true);

        castTritonTactics(List.of(targetAttacker.getId()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        advanceThroughEndOfCombat();

        assertThat(blocker.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, blocker.getId())).isZero();
    }

    @Test
    @DisplayName("Only creatures blocked by the chosen creatures are affected")
    void ignoresOtherCombatCreatures() {
        Permanent targetBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent otherBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent affectedAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent unaffectedAttacker = addCreatureReady(player1, new GrizzlyBears());
        affectedAttacker.setAttacking(true);
        unaffectedAttacker.setAttacking(true);

        castTritonTactics(List.of(targetBlocker.getId()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)
        ));

        advanceThroughEndOfCombat();

        assertThat(affectedAttacker.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, affectedAttacker.getId())).isEqualTo(1);
        assertThat(unaffectedAttacker.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, unaffectedAttacker.getId())).isZero();
    }

    @Test
    @DisplayName("The boost expires at end of turn")
    void boostExpiresAtEndOfTurn() {
        Permanent target = addTappedCreature(player2);

        castTritonTactics(List.of(target.getId()));
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.setHand(player1, List.of(new TritonTactics()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(mountain.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canResolveWithNoTargets() {
        Permanent creature = addTappedCreature(player2);

        castTritonTactics(List.of());

        assertThat(creature.isTapped()).isTrue();
        assertThat(PermanentGrants.toughnessBoostOf(gd, creature)).isZero();
        harness.assertInGraveyard(player1, "Triton Tactics");
    }

    @Test
    void remembersBlocksWhenCastAfterBlockersAreDeclared() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        castTritonTactics(List.of(blocker.getId()));
        advanceThroughEndOfCombat();

        harness.performUntapStep(player1);
        assertThat(attacker.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(attacker.isTapped()).isFalse();
    }

    @Test
    void delayedTapWaitsForItsTriggerToResolve() {
        Permanent blocker = addCreatureReady(player2, new GiantSpider());
        Permanent attacker = addCreatureReady(player1, new GiantSpider());
        attacker.setAttacking(true);
        castTritonTactics(List.of(blocker.getId()));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(attacker.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(attacker.isTapped()).isTrue();
    }

    @Test
    void castingDuringEndOfCombatDoesNotTapInThatSameStep() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();

        castTritonTactics(List.of(blocker.getId()));
        harness.passBothPriorities();

        assertThat(attacker.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, attacker.getId())).isZero();
    }

    @Test
    void delayedTapExpiresIfThereIsNoMoreCombatThisTurn() {
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        castTritonTactics(List.of(blocker.getId()));
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();

        harness.forceActivePlayer(player2);
        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        advanceThroughEndOfCombat();

        assertThat(attacker.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, attacker.getId())).isZero();
    }

    @Test
    void locksFromTwoCombatsOnlyPreventTheSameNextUntapStep() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        castTritonTactics(List.of(blocker.getId()));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        advanceThroughEndOfCombat();
        resolveAllTriggers();

        attacker.untap();
        attacker.setAttacking(true);
        castTritonTactics(List.of(blocker.getId()));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        advanceThroughEndOfCombat();
        resolveAllTriggers();

        harness.performUntapStep(player1);
        assertThat(attacker.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(attacker.isTapped()).isFalse();
    }

    private void castTritonTactics(List<UUID> targets) {
        harness.setHand(player1, List.of(new TritonTactics()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, targets);
    }

    private Permanent addTappedCreature(Player player) {
        Permanent perm = addCreatureReady(player, new GrizzlyBears());
        perm.tap();
        return perm;
    }

    private void advanceThroughEndOfCombat() {
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
    }

    @Test
    @DisplayName("The delayed tap trigger can be responded to")
    void delayedTapCanBeRespondedTo() {
        Permanent blocker = addCreatureReady(player2, new GiantSpider());
        Permanent attacker = addCreatureReady(player1, new GiantSpider());
        attacker.setAttacking(true);
        castTritonTactics(List.of(blocker.getId()));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new WordOfUndoing()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> {
            harness.castAndResolveInstant(player1, 0, attacker.getId());
            resolveAllTriggers();
        });

        harness.assertInHand(player1, "Giant Spider");
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, attacker.getId())).isZero();
    }
}
