package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MustAttackIfAbleEffect;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcumsWhistle.class, BalduvianBears.class, GlacialWall.class})
class ArcumsWhistleTest extends BaseCardTest {

    /** Puts an untapped Arcum's Whistle onto player1's battlefield and gives them the {3}. */
    private Permanent addReadyWhistle() {
        Permanent whistle = addCreatureReady(player1, new ArcumsWhistle());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        return whistle;
    }

    /** Sets up player2 as the active player at beginning of combat, with a Balduvian Bears out. */
    private Permanent setUpTargetForPlayer2() {
        Permanent bears = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        return bears;
    }

    private void runEndStep() {
        beginEndStep();
        resolveAllTriggers();
    }

    private void beginEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gd.interaction.clearAwaitingInput();
        harness.passUntil(player2, TurnStep.END_STEP);
    }

    @Test
    @DisplayName("A player with no way at all to make mana isn't asked, and the creature must attack (CR 118.3, 608.2d)")
    void playerWithNoManaSourceIsNotAsked() {
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(
                com.github.laxika.magicalvibes.model.PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustAttackIfAbleEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Declining the payment forces the target to attack this turn if able")
    void declineForcesAttack() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustAttackIfAbleEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Declining the payment destroys the target at end step if it didn't attack")
    void declineDestroysAtEndStepIfItDidNotAttack() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Declining the payment spares the target at end step if it attacked")
    void declineSparesTargetThatAttacked() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        declareAttackers(player2, List.of(0));

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("Paying the creature's mana value avoids both halves of the penalty")
    void payingAvoidsPenalty() {
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustAttackIfAbleEffect.class)).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("Accepting without enough mana still applies the penalty")
    void acceptingWithoutManaAppliesPenalty() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustAttackIfAbleEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Cannot target a Wall")
    void rejectsWall() {
        addReadyWhistle();
        Permanent wall = addCreatureReady(player2, new GlacialWall());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, wall.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature the active player doesn't control")
    void rejectsNonActiveController() {
        addReadyWhistle();
        Permanent own = addCreatureReady(player1, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, own.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate after attackers are declared")
    void cannotActivateAfterAttackersDeclared() {
        addReadyWhistle();
        Permanent bears = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("Cannot target a creature the active player began controlling this turn")
    void rejectsNewlyControlledCreature() {
        addReadyWhistle();
        Permanent fresh = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, fresh.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Declining the payment destroys the target that cannot legally attack")
    void declineDestroysTargetThatCannotAttack() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();
        bears.tap();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Cannot activate during a second combat phase")
    void cannotActivateInSecondCombat() {
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();
        PhaseFixtures.setCombatPhasesBegun(gd, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("The delayed destruction retains the Whistle ability's controller and source")
    void delayedDestructionBelongsToWhistleController() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        beginEndStep();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(ArcumsWhistle.class);
    }

    @Test
    @DisplayName("After declining the payment, declaring no attackers is illegal")
    void declineMakesStayingHomeIllegal() {
        giveManaSource(player2);
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThatThrownBy(() -> declareAttackers(player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("On its controller's own turn the Whistle can target their creature, and they are the one who may pay")
    void controllerPaysForOwnCreatureOnOwnTurn() {
        addReadyWhistle();
        Permanent own = addCreatureReady(player1, new BalduvianBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null, own.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.hasFloatingEffectOnPermanent(own.getId(), MustAttackIfAbleEffect.class)).isFalse();
    }

    @Test
    @DisplayName("A face-down creature can pay zero to avoid the penalty")
    void faceDownCreaturePaysZero() {
        addReadyWhistle();
        Permanent bears = setUpTargetForPlayer2();
        bears.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustAttackIfAbleEffect.class)).isFalse();
        runEndStep();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }
}
