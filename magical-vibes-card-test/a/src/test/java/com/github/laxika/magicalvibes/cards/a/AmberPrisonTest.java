package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.b.BoneMask;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.w.WildElephant;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AmberPrison.class, BoneMask.class, Forest.class, Pacifism.class, WildElephant.class})
class AmberPrisonTest extends BaseCardTest {

    // ===== Activated ability: tap target artifact / creature / land =====

    @Test
    @DisplayName("Resolving ability taps target artifact")
    void resolvingTapsTargetArtifact() {
        addReadyAmberPrison(player1);
        Permanent target = addReadyArtifact(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Resolving ability taps target creature")
    void resolvingTapsTargetCreature() {
        addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Resolving ability taps target land")
    void resolvingTapsTargetLand() {
        addReadyAmberPrison(player1);
        Permanent target = addReadyLand(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activating ability taps Amber Prison itself")
    void activatingTapsAmberPrison() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyArtifact(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(amberPrison.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot target a permanent that is not an artifact, creature, or land")
    void cannotTargetEnchantment() {
        addReadyAmberPrison(player1);
        Permanent enchantment = addReadyEnchantment(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, enchantment.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact, creature, or land");
    }

    @Test
    @DisplayName("Can target Amber Prison itself")
    void canTargetItself() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, amberPrison.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player1);

        assertThat(amberPrison.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Choosing to untap cannot override Amber Prison's self-targeted lock")
    void optionalUntapCannotOverrideSelfLock() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, amberPrison.getId());
        harness.passBothPriorities();

        advanceToNextTurn(player2);
        if (!gd.pendingMayAbilities.isEmpty()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(amberPrison.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An Amber Prison locked by another cannot choose to untap")
    void optionalUntapCannotOverrideAnotherPrisonsLock() {
        Permanent source = addReadyAmberPrison(player1);
        Permanent target = addReadyAmberPrison(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        advanceToNextTurn(player1);
        if (!gd.pendingMayAbilities.isEmpty()) {
            harness.handleMayAbilityChosen(player2, true);
        }

        assertThat(source.isTapped()).isTrue();
        assertThat(target.isTapped()).isTrue();
    }

    // ===== Prevent untap while source tapped =====

    @Test
    @DisplayName("Locked permanent does not untap while Amber Prison is tapped")
    void lockedPermanentDoesNotUntap() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(amberPrison.isTapped()).isTrue();

        // Advance to player2's turn — their creature should NOT untap
        advanceToNextTurn(player1);

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Already-tapped target remains locked while Amber Prison is tapped")
    void alreadyTappedTargetIsLocked() {
        addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        target.tap();
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        advanceToNextTurn(player1);

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Locked permanent untaps after Amber Prison is untapped")
    void lockedPermanentUntapsWhenSourceUntaps() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        // player1's turn — choose to UNTAP Amber Prison
        advanceToNextTurnWithMayChoice(player2, true);
        assertThat(amberPrison.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();

        // player2's turn — their creature should now untap (lock cleared)
        advanceToNextTurn(player1);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untap lock does not resume if Amber Prison is tapped again")
    void lockDoesNotResumeAfterSourceRetaps() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        advanceToNextTurnWithMayChoice(player2, true);
        assertThat(amberPrison.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();

        amberPrison.tap();
        advanceToNextTurn(player1);

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Your own locked creature stays tapped in the untap step in which Amber Prison untaps")
    void ownLockedCreatureUntapsOneStepAfterSource() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player1);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        advanceToNextTurnWithMayChoice(player2, true);
        assertThat(amberPrison.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();

        advanceToNextTurn(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapping the locked permanent another way does not end the lock")
    void lockSurvivesTargetUntappingAndRetapping() {
        addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        target.untap();
        target.tap();
        advanceToNextTurn(player1);

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Locked permanent untaps when Amber Prison leaves the battlefield")
    void lockedPermanentUntapsWhenSourceRemoved() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, amberPrison);

        advanceToNextTurn(player1);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapping Amber Prison before resolution prevents the untap lock")
    void untappingSourceBeforeResolutionPreventsLock() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        amberPrison.untap();
        amberPrison.tap();
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();

        advanceToNextTurn(player1);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("If Amber Prison leaves before resolution, the target can untap normally")
    void sourceLeavesBeforeResolution() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyCreature(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, amberPrison);
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();

        advanceToNextTurn(player1);

        assertThat(target.isTapped()).isFalse();
    }

    // ===== May not untap during untap step =====

    @Test
    @DisplayName("Choosing to untap Amber Prison actually untaps it")
    void choosingToUntapWorks() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        amberPrison.tap();

        advanceToNextTurnWithMayChoice(player2, true);

        assertThat(amberPrison.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Choosing NOT to untap Amber Prison keeps it tapped")
    void choosingNotToUntapKeepsTapped() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        amberPrison.tap();

        advanceToNextTurnWithMayChoice(player2, false);

        assertThat(amberPrison.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Keeping Amber Prison tapped maintains lock across multiple turns")
    void keepingTappedMaintainsLockAcrossTurns() {
        Permanent amberPrison = addReadyAmberPrison(player1);
        Permanent target = addReadyLand(player2);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        // player2's turn — land stays tapped
        advanceToNextTurn(player1);
        assertThat(target.isTapped()).isTrue();

        // player1's turn — choose NOT to untap Amber Prison
        advanceToNextTurnWithMayChoice(player2, false);
        assertThat(amberPrison.isTapped()).isTrue();

        // player2's turn — land STILL stays tapped
        advanceToNextTurn(player1);
        assertThat(target.isTapped()).isTrue();
    }

    // ===== Helpers =====

    private Permanent addReadyAmberPrison(Player player) {
        return harness.addToBattlefieldAndReturn(player, new AmberPrison());
    }

    private Permanent addReadyArtifact(Player player) {
        return harness.addToBattlefieldAndReturn(player, new BoneMask());
    }

    private Permanent addReadyCreature(Player player) {
        return addCreatureReady(player, new WildElephant());
    }

    private Permanent addReadyLand(Player player) {
        return harness.addToBattlefieldAndReturn(player, new Forest());
    }

    private Permanent addReadyEnchantment(Player player) {
        return harness.addToBattlefieldAndReturn(player, new Pacifism());
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Player newActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.performUntapStep(newActivePlayer);
        harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));
    }

    private void advanceToNextTurnWithMayChoice(Player currentActivePlayer, boolean acceptUntap) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Player newActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.performUntapStep(newActivePlayer);
        harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));
        harness.handleMayAbilityChosen(newActivePlayer, acceptUntap);
    }
}
