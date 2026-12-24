package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AllOutAssault.class, GrizzlyBears.class, Mountain.class, Opalescence.class})
class AllOutAssaultTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures you control get +1/+1 and deathtouch, opposing creatures don't")
    void boostsControlledCreaturesAndGrantsDeathtouch() {
        harness.addToBattlefield(player1, new AllOutAssault());
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingBear = addCreatureReady(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.DEATHTOUCH)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingBear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opposingBear, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Entering during your main phase adds a combat and main phase and untaps your creatures on the next attack")
    void enteringDuringMainPhaseAddsCombatAndMainPhaseAndSchedulesNextAttackUntap() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent tappedCreature = addCreatureReady(player1, new GrizzlyBears());
        tappedCreature.tap();

        castFromPostcombatMainPhase();

        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        declareAttackers(List.of(0));
        assertThat(attacker.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(attacker.isTapped()).isFalse();
        assertThat(tappedCreature.isTapped()).isFalse();
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.END_STEP);
    }

    @Test
    @DisplayName("The untap ability triggers only on the next attack, not on later ones")
    void nextAttackUntapTriggerFiresOnlyOnce() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castFromPostcombatMainPhase();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        declareAttackers(List.of(0));

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("All-Out Assault"));
    }

    @Test
    @DisplayName("All-Out Assault gets its own bonus while it is a creature")
    void animatedAssaultAlsoReceivesItsOwnBonus() {
        Permanent assault = harness.addToBattlefieldAndReturn(player1, new AllOutAssault());
        harness.addToBattlefield(player1, new Opalescence());

        assertThat(gqs.isCreature(gd, assault)).isTrue();
        assertThat(gqs.getEffectivePower(gd, assault)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, assault)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, assault, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Entering during your combat phase doesn't trigger")
    void enteringOutsideMainPhaseDoesNotTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.enterBattlefieldAndReturn(player1, new AllOutAssault());

        assertThat(gd.stack).isEmpty();
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
    }

    @Test
    @DisplayName("Entering during an opponent's main phase doesn't trigger")
    void enteringDuringOpponentsMainPhaseDoesNotTrigger() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.enterBattlefieldAndReturn(player1, new AllOutAssault());

        assertThat(gd.stack).isEmpty();
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
    }

    @Test
    @DisplayName("Declaring no attackers doesn't use up the delayed untap")
    void declaringNoAttackersDoesNotConsumeDelayedUntap() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castFromPostcombatMainPhase();

        declareAttackers(List.of());
        assertThat(gd.stack).isEmpty();
        declareAttackers(List.of(0));
        assertThat(attacker.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(attacker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The untap affects creatures you control as it resolves, not opposing creatures")
    void delayedUntapIncludesCreaturesEnteringLaterButNotOpposingCreatures() {
        addCreatureReady(player1, new GrizzlyBears());
        castFromPostcombatMainPhase();
        declareAttackers(List.of(0));
        Permanent laterCreature = addCreatureReady(player1, new GrizzlyBears());
        laterCreature.tap();
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        opposingCreature.tap();
        harness.passBothPriorities();

        assertThat(laterCreature.isTapped()).isFalse();
        assertThat(opposingCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Entering precombat adds a combat and main phase before the turn's normal combat")
    void enteringDuringPrecombatMainPhaseAddsAnExtraCombatBeforeNormalCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new AllOutAssault(), "{2}{R}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();
        declareAttackers(List.of());
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The delayed untap expires at end of turn if you didn't attack")
    void unusedDelayedUntapExpiresAtEndOfTurn() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castFromPostcombatMainPhase();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        declareAttackers(player1, List.of(0));

        assertThat(attacker.isTapped()).isTrue();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("All-Out Assault"));
    }

    @Test
    @DisplayName("The delayed untap still happens after All-Out Assault leaves, but its bonus ends")
    void delayedUntapSurvivesSourceLeaving() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castFromPostcombatMainPhase();
        Permanent assault = findPermanent(player1, "All-Out Assault");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, assault));

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DEATHTOUCH)).isFalse();

        declareAttackers(List.of(0));
        assertThat(attacker.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(attacker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The delayed untap leaves your noncreature permanents tapped")
    void delayedUntapDoesNotUntapLands() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Mountain());
        land.tap();
        castFromPostcombatMainPhase();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(attacker.isTapped()).isFalse();
        assertThat(land.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Entering postcombat gives one more combat, then a main phase, then the end step")
    void enteringPostcombatAddsExactlyOneCombatAndMainPhase() {
        castFromPostcombatMainPhase();
        int combatsBefore = gd.combatPhasesThisTurn();

        harness.passUntilWithNoAttackers(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.passUntilWithNoAttackers(player1, TurnStep.POSTCOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);

        assertThat(gd.combatPhasesThisTurn()).isEqualTo(combatsBefore + 1);
    }

    private void castFromPostcombatMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new AllOutAssault(), "{2}{R}{W}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
