package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LodestoneBauble.class, Forest.class, Island.class, HillGiant.class, GrizzlyBears.class})
class LodestoneBaubleTest extends BaseCardTest {

    private Permanent addBauble() {
        Permanent bauble = addCreatureReady(player1, new LodestoneBauble());
        harness.addMana(player1, ManaColor.GREEN, 1);
        return bauble;
    }

    private int baubleIndex(Permanent bauble) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(bauble);
    }

    @Test
    @DisplayName("The controller chooses the lands' library order during resolution")
    void ownGraveyardLandsGoOnTopOfLibrary() {
        Permanent bauble = addBauble();

        Card forest = new Forest();
        Card island = new Island();
        harness.setGraveyard(player1, List.of(forest, island));
        harness.setLibrary(player1, List.of(new HillGiant(), new GrizzlyBears()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId(), island.getId()));
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.playerId()).isEqualTo(player1.getId());
        int forestIndex = reorder.cards().indexOf(forest);
        int islandIndex = reorder.cards().indexOf(island);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardOrder(List.of(islandIndex, forestIndex)));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(4);
        assertThat(library.get(0).getId()).isEqualTo(island.getId());
        assertThat(library.get(1).getId()).isEqualTo(forest.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .doesNotContain(forest.getId(), island.getId());
    }

    @Test
    @DisplayName("The graveyard's owner draws a card at the beginning of the next turn's upkeep")
    void graveyardOwnerDrawsAtNextUpkeep() {
        Permanent bauble = addBauble();

        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.setLibrary(player2, List.of(new HillGiant(), new GrizzlyBears()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of(forest.getId()));
        harness.passBothPriorities();

        // The card moved to its own owner's library, and the delayed draw belongs to that owner.
        assertThat(gd.playerDecks.get(player2.getId()).get(0).getId()).isEqualTo(forest.getId());
        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().watchedPlayerId()).isEqualTo(player2.getId());

        int handBefore = gd.playerHands.get(player2.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerHands.get(player2.getId()).get(handBefore).getId()).isEqualTo(forest.getId());
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The targets' owner is chosen without a prompt")
    void targetsOwnerIsChosenUnasked() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of(forest.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With no card targeted the controller chooses any player as the ability is activated, before priority passes")
    void zeroTargetsPlayerIsChosenOnActivation() {
        Permanent bauble = addBauble();

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of());

        assertThat(gd.stack).hasSize(1);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validPlayerIds()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).hasSize(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("With no card targeted the player chosen on activation draws at the next upkeep, unasked at resolution")
    void zeroTargetsChosenOpponentDraws() {
        Permanent bauble = addBauble();
        harness.setLibrary(player2, List.of(new HillGiant(), new GrizzlyBears()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().watchedPlayerId()).isEqualTo(player2.getId());

        int opponentHandBefore = gd.playerHands.get(player2.getId()).size();
        int ownHandBefore = gd.playerHands.get(player1.getId()).size();
        advanceToUpkeep(player2);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandBefore + 1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(ownHandBefore);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("With no card targeted the controller may choose themselves to draw")
    void zeroTargetsControllerMayChooseThemselves() {
        Permanent bauble = addBauble();
        harness.setLibrary(player1, List.of(new HillGiant(), new GrizzlyBears()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bauble.getCard());
        int handBefore = gd.playerHands.get(player1.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("The draw waits for the next turn's upkeep, not another upkeep of this turn")
    void drawWaitsForTheNextTurnsUpkeep() {
        advanceToUpkeep(player1);
        Permanent bauble = addBauble();
        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.setLibrary(player2, List.of(new HillGiant(), new GrizzlyBears()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0, List.of(forest.getId()));
        harness.passBothPriorities();
        int handBefore = gd.playerHands.get(player2.getId()).size();

        advanceToUpkeep(player1);
        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore);

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1).contains(forest);
    }

    @Test
    @DisplayName("Basic land cards in either graveyard can be targeted")
    void offersBasicLandsFromEitherGraveyard() {
        Permanent bauble = addBauble();

        Card ownForest = new Forest();
        Card opponentIsland = new Island();
        Card nonBasic = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownForest, nonBasic));
        harness.setGraveyard(player2, List.of(opponentIsland));

        ValidTargetsResponse response = harness.getValidTargetService().computeValidTargetsForAbility(
                gd, bauble.getCard(), bauble.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst(),
                player1.getId(), baubleIndex(bauble));

        assertThat(response.validGraveyardCardIds())
                .containsExactlyInAnyOrder(ownForest.getId(), opponentIsland.getId());
    }

    @Test
    @DisplayName("Zero to four cards may be targeted")
    void reportsOptionalTargetRange() {
        Permanent bauble = addBauble();

        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(forest));

        ValidTargetsResponse response = harness.getValidTargetService().computeValidTargetsForAbility(
                gd, bauble.getCard(), bauble.getCard().getActivatedAbilities(Zone.BATTLEFIELD).getFirst(),
                player1.getId(), baubleIndex(bauble));

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.minTargets()).isZero();
        softly.assertThat(response.maxTargets()).isEqualTo(4);
        softly.assertAll();
    }

    @Test
    @DisplayName("Only basic land cards are legal targets")
    void rejectsNonBasicLandTarget() {
        Permanent bauble = addBauble();

        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));

        int index = baubleIndex(bauble);
        UUID bearsId = bears.getId();
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of(bearsId)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("All targets must come from a single player's graveyard")
    void rejectsTargetsSpanningTwoGraveyards() {
        Permanent bauble = addBauble();

        Card mine = new Forest();
        Card theirs = new Island();
        harness.setGraveyard(player1, List.of(mine));
        harness.setGraveyard(player2, List.of(theirs));

        int index = baubleIndex(bauble);
        List<UUID> targets = List.of(mine.getId(), theirs.getId());
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, index, 0, targets))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("At most four cards may be targeted")
    void rejectsMoreThanFourTargets() {
        Permanent bauble = addBauble();

        List<Card> lands = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Island());
        harness.setGraveyard(player1, lands);

        int index = baubleIndex(bauble);
        List<UUID> targets = lands.stream().map(Card::getId).toList();
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, index, 0, targets))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target still in the graveyard is put back and its owner still draws")
    void remainingLegalTargetIsReturnedAndItsOwnerStillDraws() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        Card island = new Island();
        harness.setGraveyard(player2, List.of(forest, island));
        harness.setLibrary(player2, List.of(new HillGiant()));

        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId(), island.getId()));
        harness.setGraveyard(player2, List.of(island));
        harness.setExile(player2, List.of(forest));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).startsWith(island).doesNotContain(forest);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP).getFirst().watchedPlayerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("With every target gone the ability does not resolve and nobody draws")
    void allTargetsLeavingTheGraveyardPreventsTheDelayedDraw() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId()));
        harness.setGraveyard(player2, List.of());
        harness.setExile(player2, List.of(forest));
        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bauble.getCard());
    }

    @Test
    @DisplayName("The activating player controls the delayed draw even when an opponent draws")
    void activatorControlsTheDelayedTriggerEvenWhenOpponentDraws() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.setLibrary(player2, List.of(new HillGiant()));
        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId()));
        harness.passBothPriorities();

        advanceToUpkeep(player2);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 1).contains(forest);
    }

    @Test
    @DisplayName("The draw happens at the next upkeep, whoever's turn it is, and only once")
    void ownGraveyardDrawOccursOnOpponentsUpkeepAndOnlyOnce() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(forest));
        harness.setLibrary(player1, List.of(new HillGiant(), new GrizzlyBears()));
        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId()));
        harness.passBothPriorities();

        int handBefore = gd.playerHands.get(player1.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1).contains(forest);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("The controller orders the cards on top of the opponent's library")
    void controllerChoosesTheOrderInOpponentsLibrary() {
        Permanent bauble = addBauble();
        Card forest = new Forest();
        Card island = new Island();
        harness.setGraveyard(player2, List.of(forest, island));
        harness.setLibrary(player2, List.of(new HillGiant()));
        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                List.of(forest.getId(), island.getId()));
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.playerId()).isEqualTo(player1.getId());
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(
                List.of(reorder.cards().indexOf(forest), reorder.cards().indexOf(island))));

        assertThat(gd.playerDecks.get(player2.getId())).startsWith(forest, island);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest, island);
    }

    @Test
    @DisplayName("Four basic lands can be targeted and the costs are paid on activation")
    void canTargetFourBasicLandsAndPaysCostsImmediately() {
        Permanent bauble = addBauble();
        List<Card> lands = List.of(new Forest(), new Forest(), new Island(), new Island());
        harness.setGraveyard(player1, lands);
        harness.activateAbilityWithGraveyardTargets(player1, baubleIndex(bauble), 0,
                lands.stream().map(Card::getId).toList());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bauble);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bauble.getCard()).containsAll(lands);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.cards()).containsExactlyInAnyOrderElementsOf(lands);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2, 3)));
        assertThat(gd.playerDecks.get(player1.getId())).containsAll(lands);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
    }

    @Test
    @DisplayName("Cannot be activated while tapped")
    void cannotActivateWhileTapped() {
        Permanent bauble = addBauble();
        bauble.tap();
        int index = baubleIndex(bauble);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bauble);
    }

    @Test
    @DisplayName("Cannot be activated without {1}")
    void cannotActivateWithoutOneMana() {
        Permanent bauble = addCreatureReady(player1, new LodestoneBauble());
        int index = baubleIndex(bauble);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bauble);
    }
}
