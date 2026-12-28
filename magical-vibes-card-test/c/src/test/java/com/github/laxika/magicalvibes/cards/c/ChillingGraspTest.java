package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChillingGrasp.class, GrizzlyBears.class, Forest.class, RavensCrime.class})
class ChillingGraspTest extends BaseCardTest {

    @Test
    @DisplayName("Taps both target creatures and locks their next untap step")
    void tapsTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castChillingGrasp(List.of(first.getId(), second.getId()));

        assertThat(first.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, first.getId())).isEqualTo(1);
        assertThat(second.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, second.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("May target a single creature")
    void tapsSingleCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castChillingGrasp(List.of(bears.getId()));

        assertThat(bears.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bears.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new ChillingGrasp()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Discarding Chilling Grasp exiles it and offers madness cast")
    void discardTriggersMadness() {
        ChillingGrasp grasp = discardViaRavensCrime();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(grasp.getId()));
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getDescription()).contains("madness");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Accepting madness cast pays {3}{U} and taps a target creature")
    void acceptingMadnessTapsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        discardViaRavensCrime();
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bears.getId())).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Chilling Grasp");
    }

    @Test
    @DisplayName("Madness cast asks for up to two targets and taps both chosen creatures")
    void madnessCastTapsTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        discardViaRavensCrime();
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, first.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, second.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Resolves with no targets and taps nothing")
    void mayResolveWithoutTargets() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castChillingGrasp(List.of());

        assertThat(bears.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bears.getId())).isZero();
        harness.assertInGraveyard(player1, "Chilling Grasp");
    }

    @Test
    @DisplayName("An already tapped target stays tapped only through its controller's next untap step")
    void alreadyTappedCreatureSkipsOnlyItsControllersNextUntap() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.tap();
        castChillingGrasp(List.of(bears.getId()));

        harness.performUntapStep(player1);
        assertThat(bears.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(bears.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Each target skips its own controller's next untap step")
    void mayTargetCreaturesControlledByDifferentPlayers() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castChillingGrasp(List.of(own.getId(), opposing.getId()));

        harness.performUntapStep(player1);
        assertThat(own.isTapped()).isTrue();
        assertThat(opposing.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(own.isTapped()).isFalse();
        harness.performUntapStep(player2);
        assertThat(opposing.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(opposing.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Declining the madness cast moves the card from exile to the graveyard")
    void decliningMadnessMovesCardFromExileToGraveyard() {
        ChillingGrasp grasp = discardViaRavensCrime();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(grasp.getId()));
        harness.assertInGraveyard(player1, "Chilling Grasp");
    }

    @Test
    @DisplayName("Can be cast for madness with no creatures on the battlefield")
    void madnessCanBeCastWithoutAnyCreaturesOnBattlefield() {
        discardViaRavensCrime();
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Chilling Grasp");
    }

    @Test
    @DisplayName("The remaining legal target is still tapped and locked")
    void remainingLegalTargetStillGetsTappedAndLocked() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ChillingGrasp()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(first);

        harness.passBothPriorities();

        assertThat(second.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(second.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(second.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot choose more than two creatures")
    void cannotChooseMoreThanTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ChillingGrasp()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castChillingGrasp(List<UUID> targets) {
        harness.setHand(player1, List.of(new ChillingGrasp()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAndResolveInstant(player1, 0, targets);
    }

    private ChillingGrasp discardViaRavensCrime() {
        ChillingGrasp grasp = new ChillingGrasp();
        harness.setHand(player1, List.of(grasp));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        return grasp;
    }
}
