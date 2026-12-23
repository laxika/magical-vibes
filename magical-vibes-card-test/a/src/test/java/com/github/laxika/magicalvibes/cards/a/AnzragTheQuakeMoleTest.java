package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FullThrottle;
import com.github.laxika.magicalvibes.cards.g.GravestoneStrider;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnzragTheQuakeMole.class, Forest.class, FullThrottle.class, GravestoneStrider.class})
class AnzragTheQuakeMoleTest extends BaseCardTest {

    @Test
    @DisplayName("Becoming blocked untaps each creature you control and grants an additional combat")
    void becomingBlockedUntapsCreaturesAndGrantsAdditionalCombat() {
        Permanent anzrag = addCreatureReady(player1, new AnzragTheQuakeMole());
        Permanent attacker = addCreatureReady(player1, new GravestoneStrider());
        Permanent tappedCreature = addCreatureReady(player1, new GravestoneStrider());
        tappedCreature.tap();
        addCreatureReady(player2, new GravestoneStrider());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(anzrag.isTapped()).isFalse();
        assertThat(attacker.isTapped()).isFalse();
        assertThat(tappedCreature.isTapped()).isFalse();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activated ability makes Anzrag must be blocked this turn")
    void activatedAbilityMakesSourceMustBeBlocked() {
        harness.addToBattlefield(player1, new AnzragTheQuakeMole());
        addCreatureReady(player2, new GravestoneStrider());
        addCreatureReady(player2, new GravestoneStrider());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent anzrag = findPermanent(player1, "Anzrag, the Quake-Mole");
        assertThat(gd.hasFloatingEffectOnPermanent(anzrag.getId(), MustBeBlockedIfAbleEffect.class)).isTrue();

        anzrag.setAttacking(true);
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be blocked");
    }

    @Test
    @DisplayName("Activated must-be-blocked requirement wears off at end of turn")
    void activatedRequirementWearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new AnzragTheQuakeMole());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent anzrag = findPermanent(player1, "Anzrag, the Quake-Mole");
        assertThat(gd.hasFloatingEffectOnPermanent(anzrag.getId(), MustBeBlockedIfAbleEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Assigning the only blocker elsewhere cannot evade Anzrag's requirement")
    void cannotEvadeRequirementByBlockingAnotherAttacker() {
        addCreatureReady(player1, new AnzragTheQuakeMole());
        addCreatureReady(player1, new GravestoneStrider());
        addCreatureReady(player2, new GravestoneStrider());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0, 1));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be blocked");
    }

    @Test
    @DisplayName("Multiple blockers cause only one becomes-blocked trigger")
    void multipleBlockersTriggerOnlyOnce() {
        Permanent anzrag = addCreatureReady(player1, new AnzragTheQuakeMole());
        addCreatureReady(player2, new GravestoneStrider());
        addCreatureReady(player2, new GravestoneStrider());
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(anzrag.isTapped()).isFalse();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
    }

    @Test
    @DisplayName("Becoming blocked doesn't untap noncreature permanents or an opponent's creatures")
    void untapsOnlyCreaturesYouControl() {
        Permanent anzrag = addCreatureReady(player1, new AnzragTheQuakeMole());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.tap();
        addCreatureReady(player2, new GravestoneStrider());
        Permanent opponentCreature = addCreatureReady(player2, new GravestoneStrider());
        opponentCreature.tap();

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(anzrag.isTapped()).isFalse();
        assertThat(land.isTapped()).isTrue();
        assertThat(opponentCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Anzrag must be blocked again in the additional combat, and each block adds another combat")
    void requirementAndTriggerApplyInAdditionalCombat() {
        addCreatureReady(player1, new AnzragTheQuakeMole());
        addCreatureReady(player2, new GravestoneStrider());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        attackWithAnzragAndBlock();
        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);

        declareAttackersAndPrepareBlockers(List.of(0));
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be blocked");
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();
        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);

        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
    }

    @Test
    @DisplayName("Anzrag's additional combat still happens when it is blocked in the last combat Full Throttle added after a postcombat main phase")
    void addsCombatAfterLastFullThrottleCombat() {
        addCreatureReady(player1, new AnzragTheQuakeMole());
        addCreatureReady(player2, new GravestoneStrider());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new FullThrottle(), "{4}{R}{R}");
        harness.passBothPriorities();

        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();
        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();

        attackWithAnzragAndBlock();
        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();

        endCombatPhase();
        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
    }

    private void attackWithAnzragAndBlock() {
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();
    }

    /** Skips to the end of the current combat phase, without combat damage, and advances to the step after it. */
    private void endCombatPhase() {
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        gs.advanceStep(gd);
    }

    @Test
    @DisplayName("Only one creature must block Anzrag; another may remain unassigned")
    void oneBlockerSatisfiesRequirement() {
        addCreatureReady(player1, new AnzragTheQuakeMole());
        addCreatureReady(player2, new GravestoneStrider());
        addCreatureReady(player2, new GravestoneStrider());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapped opposing creatures need not block and are not untapped")
    void tappedOpposingCreatureCannotBlock() {
        addCreatureReady(player1, new AnzragTheQuakeMole());
        Permanent defender = addCreatureReady(player2, new GravestoneStrider());
        defender.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Permanent anzrag = findPermanent(player1, "Anzrag, the Quake-Mole");
        anzrag.setAttacking(true);
        anzrag.tap();
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of());

        assertThat(anzrag.isTapped()).isTrue();
        assertThat(defender.isTapped()).isTrue();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }
}

