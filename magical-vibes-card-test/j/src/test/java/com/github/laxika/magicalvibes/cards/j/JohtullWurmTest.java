package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DazzlingBeauty;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({JohtullWurm.class, GrizzlyBears.class, DazzlingBeauty.class, Unsummon.class})
class JohtullWurmTest extends BaseCardTest {

    @Test
    @DisplayName("With a single blocker the wurm is unaffected")
    void oneBlockerNoPenalty() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isZero();
    }

    @Test
    @DisplayName("With two blockers the wurm gets -2/-1 until end of turn")
    void twoBlockersMinusTwoMinusOne() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isEqualTo(-1);
    }

    @Test
    @DisplayName("With three blockers the penalty scales to -4/-2")
    void threeBlockersMinusFourMinusTwo() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0),
                new BlockerAssignment(2, 0)
        ));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isEqualTo(-4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isEqualTo(-2);
    }

    @Test
    @DisplayName("The blocker penalty wears off at end of turn")
    void penaltyExpiresAtEndOfTurn() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isEqualTo(-1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isZero();
    }

    @Test
    @DisplayName("If unblocked no penalty is applied")
    void unblockedNoPenalty() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isZero();
    }

    @Test
    @DisplayName("Becoming blocked without a creature blocking it does not apply a penalty")
    void blockedWithoutCreatureNoPenalty() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(List.of(0));

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new DazzlingBeauty()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstant(player2, 0, wurm.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, wurm)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isZero();
    }

    @Test
    @DisplayName("The penalty counts blockers remaining when the trigger resolves")
    void blockerReturnedBeforeResolutionReducesPenalty() {
        Permanent wurm = addCreatureReady(player1, new JohtullWurm());
        wurm.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0),
                new BlockerAssignment(2, 0)
        ));
        assertThat(gd.stack).hasSize(1);
        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isZero();

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, blocker.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        assertThat(PermanentGrants.powerBoostOf(gd, wurm)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, wurm)).isEqualTo(-1);
    }
}
