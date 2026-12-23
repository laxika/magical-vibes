package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CircleOfProtectionRed;
import com.github.laxika.magicalvibes.cards.k.KjeldoranWarrior;
import com.github.laxika.magicalvibes.cards.k.KnightOfStromgald;
import com.github.laxika.magicalvibes.cards.n.NobleOx;
import com.github.laxika.magicalvibes.cards.p.PaleBears;
import com.github.laxika.magicalvibes.cards.p.PalaceGuard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BattleCry.class, CircleOfProtectionRed.class, KjeldoranWarrior.class, PaleBears.class,
        PalaceGuard.class, NobleOx.class, KnightOfStromgald.class})
class BattleCryTest extends BaseCardTest {

    @Test
    @DisplayName("Untaps controlled white creatures, not nonwhite, noncreature, or opponent's")
    void untapsOnlyControlledWhiteCreatures() {
        Permanent white = addCreatureReady(player1, new KjeldoranWarrior());
        white.tap();

        Permanent green = addCreatureReady(player1, new PaleBears());
        green.tap();

        Permanent noncreature = harness.addToBattlefieldAndReturn(player1, new CircleOfProtectionRed());
        noncreature.tap();

        Permanent oppWhite = addCreatureReady(player2, new KjeldoranWarrior());
        oppWhite.tap();

        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();

        assertThat(white.isTapped()).isFalse();
        assertThat(green.isTapped()).isTrue();
        assertThat(noncreature.isTapped()).isTrue();
        assertThat(oppWhite.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Whenever a creature blocks this turn, it gets +0/+1 until end of turn")
    void blockerGetsPlusZeroPlusOne() {
        Permanent attacker = addCreatureReady(player1, new PaleBears());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new KjeldoranWarrior());

        harness.castFromHand(player2, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();

        prepareDeclareBlockers(player1);

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        // Delayed trigger on the stack — resolve it.
        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("A blocker gets only one boost even when blocking multiple attackers")
    void blockerBoostTriggersOncePerBlockingCreature() {
        Permanent attackerOne = addCreatureReady(player1, new PaleBears());
        attackerOne.setAttacking(true);

        Permanent attackerTwo = addCreatureReady(player1, new PaleBears());
        attackerTwo.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new PalaceGuard());

        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();

        prepareDeclareBlockers(player1);

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerOneIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attackerOne);
        int attackerTwoIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attackerTwo);
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(blockerIdx, attackerOneIdx),
                new BlockerAssignment(blockerIdx, attackerTwoIdx)));

        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("Two Battle Cry spells give a blocker +0/+2")
    void multipleBattleCrySourcesStack() {
        Permanent attacker = addCreatureReady(player1, new PaleBears());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new KjeldoranWarrior());

        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();
        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();

        prepareDeclareBlockers(player1);

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("Blocker boost wears off at end of turn")
    void blockerBoostExpiresAtEndOfTurn() {
        Permanent attacker = addCreatureReady(player1, new PaleBears());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new KjeldoranWarrior());

        harness.castFromHand(player2, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();

        prepareDeclareBlockers(player1);

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));
        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("All blocking creatures get the boost, including nonwhite opposing creatures")
    void boostsEveryBlockerRegardlessOfColorOrController() {
        Permanent attacker = addCreatureReady(player1, new PaleBears());
        Permanent whiteBlocker = addCreatureReady(player2, new KjeldoranWarrior());
        Permanent greenBlocker = addCreatureReady(player2, new PaleBears());

        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, whiteBlocker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, greenBlocker)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, whiteBlocker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, greenBlocker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("A blocker with protection from white still gets the boost because it is not targeted")
    void boostsBlockerWithProtectionFromWhite() {
        addCreatureReady(player1, new PaleBears());
        Permanent blocker = addCreatureReady(player2, new KnightOfStromgald());

        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            resolveAllTriggers();
        });

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("Casting Battle Cry after blockers are declared does not boost existing blockers")
    void doesNotRetroactivelyBoostBlockers() {
        addCreatureReady(player1, new PaleBears());
        Permanent blocker = addCreatureReady(player2, new PaleBears());
        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            harness.castFromHand(player1, new BattleCry(), "{2}{W}");
            harness.passBothPriorities();
        });

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("The delayed blocker boost expires even when no creature blocked that turn")
    void unusedDelayedBoostDoesNotCarryOverToNextTurn() {
        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        addCreatureReady(player1, new PaleBears());
        Permanent blocker = addCreatureReady(player2, new PaleBears());
        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))));
        resolveAllTriggers();

        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("A creature made to block multiple attackers by an effect gets only one boost")
    void effectCreatingMultipleBlocksTriggersOnlyOnce() {
        Permanent firstAttacker = addCreatureReady(player1, new PaleBears());
        Permanent secondAttacker = addCreatureReady(player1, new PaleBears());
        addCreatureReady(player2, new KjeldoranWarrior());
        harness.castFromHand(player1, new BattleCry(), "{2}{W}");
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0, 1));

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of());
            harness.castFromHand(player2, new NobleOx(), "{3}{W}");
            harness.passBothPriorities();
            resolveAllTriggers();
        });

        Permanent blocker = findPermanent(player2, "Noble Ox");
        assertThat(blocker.getBlockingTargetIds())
                .containsExactlyInAnyOrder(firstAttacker.getId(), secondAttacker.getId());
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
    }
}
