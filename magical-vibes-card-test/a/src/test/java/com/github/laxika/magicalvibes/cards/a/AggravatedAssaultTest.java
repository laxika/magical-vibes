package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FullThrottle;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AggravatedAssault.class, FullThrottle.class, GlorySeeker.class})
class AggravatedAssaultTest extends BaseCardTest {

    @Test
    @DisplayName("Activation untaps your creatures and grants an additional combat/main phase pair")
    void activationUntapsCreaturesAndGrantsAdditionalCombatMainPhasePair() {
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new AggravatedAssault());
        enchantment.tap();
        Permanent creature = addCreatureReady(player1, new GlorySeeker());
        creature.tap();
        Permanent opponentCreature = addCreatureReady(player2, new GlorySeeker());
        opponentCreature.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(enchantment.isTapped()).isTrue();
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activation is restricted to sorcery speed")
    void activationIsRestrictedToSorcerySpeed() {
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("Additional combat and main phases follow the current main phase")
    void additionalCombatAndMainPhasesFollowCurrentMainPhase() {
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isZero();

        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);

        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
    }

    @Test
    @DisplayName("Multiple postcombat activations add separate combat/main pairs before the end step")
    void multiplePostcombatActivationsAddSeparatePairs() {
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.RED, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        for (int i = 0; i < 2; i++) {
            gs.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            gs.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
            gs.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
            gs.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        }
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
    }

    @Test
    @DisplayName("Activation during an opponent's main phase is not allowed")
    void cannotActivateDuringOpponentsMainPhase() {
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature that attacked can attack again in the additional combat phase")
    void creatureCanAttackAgainInAdditionalCombat() {
        Permanent attacker = addCreatureReady(player1, new GlorySeeker());
        harness.addToBattlefield(player1, new AggravatedAssault());
        declareAttackers(List.of(0));
        assertThat(attacker.isTapped()).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        assertThat(attacker.isTapped()).isFalse();

        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        declareAttackers(List.of(0));
        assertThat(attacker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The additional main phase still follows the additional combat when Full Throttle also added combats after the same main phase")
    void additionalMainPhaseIsKeptAlongsideFullThrottle() {
        addCreatureReady(player1, new GlorySeeker());
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new FullThrottle(), "{4}{R}{R}");
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        // The most recently created phases come first (CR 500.8): combat, main, then Full Throttle's two combats.
        advanceThroughAdditionalCombat();
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);

        advanceThroughAdditionalCombat();
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);

        resolveAllTriggers();
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
    }

    /** Advances from a main phase into the combat phase after it, then to the step following that combat phase. */
    private void advanceThroughAdditionalCombat() {
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        gs.advanceStep(gd);
    }

    @Test
    @DisplayName("Activation cannot respond to an unresolved activation")
    void cannotActivateWithNonemptyStack() {
        harness.addToBattlefield(player1, new AggravatedAssault());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.RED, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("stack is empty");
        harness.passBothPriorities();
        assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(1);
    }
}
