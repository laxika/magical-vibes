package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.w.WoodElves;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AragornKingOfGondor.class, WoodElves.class})
class AragornKingOfGondorTest extends BaseCardTest {

    @Test
    @DisplayName("Entering makes its controller the monarch")
    void entersAndMakesItsControllerTheMonarch() {
        harness.enterBattlefieldAndReturn(player1, new AragornKingOfGondor());
        harness.passBothPriorities();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Entering takes the monarchy from an opponent only once the ability resolves")
    void enteringTakesTheMonarchyFromAnOpponent() {
        gd.monarchPlayerId = player2.getId();

        harness.enterBattlefieldAndReturn(player1, new AragornKingOfGondor());

        assertThat(gd.monarchPlayerId).isEqualTo(player2.getId());
        harness.passBothPriorities();
        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Attacking while its controller is the monarch stops every creature from blocking")
    void attacksAndMakesAllCreaturesUnableToBlockWhileMonarch() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player1.getId();

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, targeted, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("Attacking while an opponent is the monarch stops only the target from blocking")
    void attacksOnlyMakesTheChosenCreatureUnableToBlockWhenNotMonarch() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player2.getId();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, targeted, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }

    @Test
    @DisplayName("Attacking while there is no monarch stops only the target from blocking")
    void attackingWithNoMonarchOnlyAffectsTheTarget() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.passBothPriorities();

        assertThat(gd.monarchPlayerId).isNull();
        assertThat(bls.canBlockAttacker(gd, targeted, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }

    @Test
    @DisplayName("The monarch can choose no target and still stop every creature from blocking")
    void canDeclineTheOptionalTarget() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent blocker = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player1.getId();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, blocker, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("Choosing no target without being the monarch leaves creatures able to block")
    void decliningTargetWithoutBeingMonarchLeavesCreaturesAbleToBlock() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent blocker = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player2.getId();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, blocker, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }

    @Test
    @DisplayName("Becoming the monarch before the attack ability resolves stops every creature from blocking")
    void becomingMonarchAfterAttackingPreventsAllBlocking() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player2.getId();

        declareAttackers(List.of(0));
        gd.monarchPlayerId = player1.getId();
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("Losing the monarchy before the attack ability resolves stops only the target from blocking")
    void losingMonarchAfterAttackingOnlyPreventsTheTargetFromBlocking() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player1.getId();

        declareAttackers(List.of(0));
        gd.monarchPlayerId = player2.getId();
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, targeted, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }

    @Test
    @DisplayName("An illegal target stops the whole attack ability even while its controller is the monarch")
    void illegalChosenTargetPreventsAllEffectsEvenWhileMonarch() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        Permanent targeted = addCreatureReady(player2, new WoodElves());
        Permanent other = addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player1.getId();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(targeted.getId()));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, targeted);
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, other, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }

    @Test
    @DisplayName("The monarch's blocking restriction also covers creatures that enter after it resolves")
    void monarchRestrictionAlsoAppliesToCreaturesEnteringAfterResolution() {
        Permanent aragorn = addCreatureReady(player1, new AragornKingOfGondor());
        addCreatureReady(player2, new WoodElves());
        gd.monarchPlayerId = player1.getId();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        Permanent lateBlocker = harness.addToBattlefieldAndReturn(player2, new WoodElves());

        assertThat(bls.canBlockAttacker(gd, lateBlocker, aragorn,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("One creature dealing combat damage to the monarch triggers the monarch's ability only once")
    void combatDamageToTheMonarchTriggersOnce() {
        harness.enterBattlefieldAndReturn(player1, new AragornKingOfGondor());
        harness.passBothPriorities();
        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
        addCreatureReady(player2, new WoodElves());

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(player2, List.of(0)));
            harness.forceStep(TurnStep.COMBAT_DAMAGE);
            harness.resolveCombatDamage();

            harness.assertLife(player1, 19);
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
            resolveAllTriggers();
            assertThat(gd.monarchPlayerId).isEqualTo(player2.getId());
        });
    }
}
