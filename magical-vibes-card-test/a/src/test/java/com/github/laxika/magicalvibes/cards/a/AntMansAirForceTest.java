package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AntMansAirForce.class, Forest.class, GrizzlyBears.class})
class AntMansAirForceTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking gives the target creature -1/-0")
    void attackingGivesTargetCreatureMinusOnePower() {
        addCreatureReady(player1, new AntMansAirForce());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("With no target chosen, the ability still goes on the stack and changes no creature")
    void mayChooseNoTarget() {
        Permanent attacker = addCreatureReady(player1, new AntMansAirForce());
        Permanent bystander = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, bystander)).isZero();
    }

    @Test
    @DisplayName("Targeting itself reduces the combat damage it deals by one")
    void targetingItselfReducesItsCombatDamage() {
        addCreatureReady(player1, new AntMansAirForce());
        harness.setLife(player2, 20);

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(gd.playerBattlefields.get(player1.getId()).getFirst().getId()));
        resolveAllTriggers();
        resolveCombat();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void targetMustBeACreature() {
        addCreatureReady(player1, new AntMansAirForce());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        declareAttackers(player1, List.of(0));

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid selection");
    }

    @Test
    @DisplayName("The -1/-0 wears off at end of turn")
    void modifierWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new AntMansAirForce());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("Doesn't trigger when only another creature attacks")
    void attackingAnotherCreatureDoesNotTrigger() {
        addCreatureReady(player1, new AntMansAirForce());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
    }

    @Test
    @DisplayName("Can target itself")
    void canTargetItself() {
        Permanent attacker = addCreatureReady(player1, new AntMansAirForce());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("Can target another creature you control")
    void canTargetAnotherCreatureYouControl() {
        Permanent attacker = addCreatureReady(player1, new AntMansAirForce());
        Permanent target = addCreatureReady(player1, new AntMansAirForce());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
    }

    @Test
    @DisplayName("The ability still resolves after its source leaves the battlefield")
    void triggerStillResolvesAfterSourceLeavesBattlefield() {
        Permanent attacker = addCreatureReady(player1, new AntMansAirForce());
        Permanent target = addCreatureReady(player2, new AntMansAirForce());

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(attacker);
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("A target that left and returned is a new object and isn't affected")
    void returningTargetIsANewObjectAndIsNotAffected() {
        Permanent attacker = addCreatureReady(player1, new AntMansAirForce());
        AntMansAirForce targetCard = new AntMansAirForce();
        Permanent originalTarget = addCreatureReady(player2, targetCard);

        declareAttackers(player1, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(originalTarget.getId()));
        assertThat(gd.stack).hasSize(1);

        gd.playerBattlefields.get(player2.getId()).remove(originalTarget);
        Permanent returnedTarget = harness.addToBattlefieldAndReturn(player2, targetCard);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, returnedTarget)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, returnedTarget)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
    }
}
