package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CrystalVein;
import com.github.laxika.magicalvibes.cards.d.DarkBanishing;
import com.github.laxika.magicalvibes.cards.v.ViashinoWarrior;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarrelingAttack.class, CrystalVein.class, DarkBanishing.class, ViashinoWarrior.class})
class BarrelingAttackTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving grants trample to the target")
    void grantsTrample() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        castBarrelingAttack(target);

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Trample wears off at end of turn")
    void trampleWearsOff() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        castBarrelingAttack(target);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new CrystalVein());
        harness.setHand(player1, List.of(new BarrelingAttack()));
        harness.addMana(player1, ManaColor.RED, 4);

        UUID crystalVeinId = harness.getPermanentId(player1, "Crystal Vein");
        assertThatThrownBy(() -> harness.castInstant(player1, 0, crystalVeinId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Becoming blocked by one creature gives the target +1/+1")
    void oneBlockerGivesPlusOnePlusOne() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Becoming blocked by two creatures gives the target +2/+2")
    void twoBlockersGivePlusTwoPlusTwo() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The blocking bonus wears off at end of turn")
    void blockingBonusWearsOff() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("Staying unblocked gives no boost")
    void unblockedGivesNoBoost() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("A creature that was not the target gets no boost when blocked")
    void untargetedCreatureGetsNoBoost() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        Permanent other = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        other.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
    }

    @Test
    @DisplayName("Casting after blockers are declared does not trigger the blocking bonus")
    void castingAfterBlockersAreDeclaredDoesNotTriggerBonus() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        castBarrelingAttack(target);

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("A blocker removed before the trigger resolves is not counted")
    void blockerRemovedBeforeTriggerResolvesIsNotCounted() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        Permanent blocker = addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, blocker.getId());
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("The delayed trigger belongs to the spell's controller and has the spell as its source")
    void targetingOpponentsCreaturePreservesSpellControllerAndSource() {
        Permanent target = addCreatureReady(player2, new ViashinoWarrior());
        addCreatureReady(player1, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(BarrelingAttack.class);
        resolveAllTriggers();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two castings create separate delayed triggers that resolve independently")
    void repeatedCastingsCreateSeparateTriggers() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
        resolveAllTriggers();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("Only the remaining blocker is counted when one of two blockers is destroyed")
    void countsRemainingBlockerAtResolution() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        Permanent blocker = addCreatureReady(player2, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, blocker.getId());
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Removing the only target before resolution prevents all spell effects")
    void removedTargetMakesSpellFailToResolve() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        harness.setHand(player1, List.of(new BarrelingAttack()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, target.getId());
        harness.setHand(player2, List.of(new DarkBanishing()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        gs.passPriority(gd, player1);
        harness.castInstant(player2, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("The delayed blocking bonus expires even if the creature never became blocked that turn")
    void unusedBlockingBonusExpiresAtEndOfTurn() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Becoming blocked again in another combat of the same turn triggers the bonus again")
    void triggersAgainInAnotherCombatOfTheSameTurn() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        Permanent blocker = addCreatureReady(player2, new ViashinoWarrior());
        castBarrelingAttack(target);

        blockTarget(target);
        resolveAllTriggers();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);

        target.clearCombatState();
        blocker.clearCombatState();
        blockTarget(target);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("Cast after blockers are declared, it still gives the bonus in a later combat of the same turn")
    void castAfterBlocksTriggersInALaterCombat() {
        Permanent target = addCreatureReady(player1, new ViashinoWarrior());
        Permanent blocker = addCreatureReady(player2, new ViashinoWarrior());

        blockTarget(target);
        castBarrelingAttack(target);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();

        target.clearCombatState();
        blocker.clearCombatState();
        blockTarget(target);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    /** Player 1's first creature attacks and player 2's first creature blocks it. */
    private void blockTarget(Permanent target) {
        target.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
    }

    private void castBarrelingAttack(Permanent target) {
        harness.setHand(player1, List.of(new BarrelingAttack()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.forceActivePlayer(player1);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
    }

}
