package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DazzlingBeauty;
import com.github.laxika.magicalvibes.cards.f.FlashFoliage;
import com.github.laxika.magicalvibes.cards.g.GorillaWarrior;
import com.github.laxika.magicalvibes.cards.h.Humble;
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

@CardUsed({Retaliation.class, GorillaWarrior.class, DazzlingBeauty.class, FlashFoliage.class, Humble.class})
class RetaliationTest extends BaseCardTest {

    @Test
    @DisplayName("A creature you control gets +1/+1 when it becomes blocked")
    void ownCreatureBecomingBlockedGetsBoost() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("An unblocked creature you control does not get the boost")
    void ownUnblockedCreatureDoesNotGetBoost() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("A creature an opponent controls does not get Retaliation's trigger")
    void opponentCreatureDoesNotGetGrant() {
        addCreatureReady(player1, new Retaliation());
        Permanent attacker = addCreatureReady(player2, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new GorillaWarrior());

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0)));

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("A creature you control gets the boost once for each creature blocking it")
    void ownCreatureBecomingBlockedByMultipleCreaturesGetsBoostForEachBlocker() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());
        addCreatureReady(player2, new GorillaWarrior());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @CardUsed(DazzlingBeauty.class)
    @DisplayName("Becoming blocked without a creature does not trigger Retaliation")
    void blockedWithoutCreatureDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        harness.setHand(player2, List.of(new DazzlingBeauty()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.castAndResolveInstant(player2, 0, attacker.getId());
        resolveAllTriggers();

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, attacker)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @CardUsed(FlashFoliage.class)
    @DisplayName("A creature entering the battlefield blocking an attacker triggers Retaliation")
    void creatureEnteringAsBlockerTriggers() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        harness.setHand(player2, List.of(new FlashFoliage()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.castAndResolveInstant(player2, 0, attacker.getId());
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(1);
    }

    @Test
    @CardUsed(Humble.class)
    @DisplayName("Losing abilities after Retaliation enters removes the granted trigger")
    void creatureLosingAbilitiesDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        harness.setHand(player2, List.of(new Humble()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, attacker.getId());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("Each Retaliation grants a separate trigger")
    void multipleRetaliationsEachGrantBoost() {
        Permanent attacker = addCreatureReady(player1, new GorillaWarrior());
        attacker.setAttacking(true);
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player1, new Retaliation());
        addCreatureReady(player2, new GorillaWarrior());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(2);
    }
}
