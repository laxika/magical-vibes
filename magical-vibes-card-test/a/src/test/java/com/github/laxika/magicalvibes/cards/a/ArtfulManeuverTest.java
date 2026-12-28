package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.s.SpidersilkNet;
import com.github.laxika.magicalvibes.cards.c.Contradict;
import com.github.laxika.magicalvibes.cards.d.DromokaWarrior;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtfulManeuver.class, Contradict.class, DromokaWarrior.class, SpidersilkNet.class})
class ArtfulManeuverTest extends BaseCardTest {

    @Test
    void boostsTargetCreatureAndExilesForRebound() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(2);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();
    }

    @Test
    void boostWearsOffAtEndOfTurn() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        harness.setHand(player1, List.of(new ArtfulManeuver()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
    }

    @Test
    void reboundOffersAFreeCastAtNextUpkeep() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.CastStepTargets.class);
        harness.handlePermanentChosen(player1, bear.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Artful Maneuver");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void cannotTargetNonCreaturePermanent() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new SpidersilkNet());
        harness.setHand(player1, List.of(new ArtfulManeuver()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void canBoostAnOpponentsCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new DromokaWarrior());
        harness.setHand(player1, List.of(new ArtfulManeuver()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(2);
    }

    @Test
    void illegalTargetPreventsRebound() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, bear.getId());
        gd.playerBattlefields.get(player1.getId()).remove(bear);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Artful Maneuver");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @CardUsed({ArtfulManeuver.class, DromokaWarrior.class, Contradict.class})
    @DisplayName("A countered Artful Maneuver goes to the graveyard and does not rebound")
    void counteredSpellDoesNotRebound() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.setLibrary(player2, List.of(new DromokaWarrior()));
        harness.setHand(player2, List.of(new Contradict()));
        harness.addMana(player2, ManaColor.BLUE, 5);

        harness.castInstant(player1, 0, warrior.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, card.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, warrior)).isZero();
        harness.assertInGraveyard(player1, "Artful Maneuver");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The rebound cast can target a different creature than the original cast")
    void reboundCanTargetADifferentCreature() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new DromokaWarrior());
        harness.setHand(player1, List.of(new ArtfulManeuver()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, original.getId());
        // Both turns really end, so "until end of turn" ends in the first one's cleanup step.
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, other.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, other)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, original)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, original)).isZero();
        harness.assertInGraveyard(player1, "Artful Maneuver");
    }

    @Test
    @DisplayName("Rebound offers no cast without a legal target, and the card stays exiled")
    void reboundWithoutALegalTargetLeavesCardExiled() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, warrior.getId());
        gd.playerBattlefields.get(player1.getId()).remove(warrior);
        advanceToUpkeep(player2);
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertNotInGraveyard(player1, "Artful Maneuver");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void decliningReboundLeavesCardExiledWithoutAnotherOpportunity() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new DromokaWarrior());
        ArtfulManeuver card = new ArtfulManeuver();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, bear.getId());

        advanceToUpkeep(player2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isNotEmpty();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotInGraveyard(player1, "Artful Maneuver");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();

        advanceToUpkeep(player2);
        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }
}
