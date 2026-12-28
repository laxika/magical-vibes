package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AxavarFateThief.class, Forest.class, GrizzlyBears.class})
class AxavarFateThiefTest extends BaseCardTest {

    @Test
    @DisplayName("With void, the end step trigger discards a card, then heists three random nonland cards")
    void voidDiscardsThenHeistsThreeRandomNonlandCards() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        Permanent leavingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, leavingCreature));

        Card discarded = new Forest();
        Card land = new Forest();
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player2, List.of(land, first, second, third));

        for (var playerId : gd.orderedPlayerIds) {
            var stops = new java.util.HashSet<>(gd.playerAutoStopSteps.getOrDefault(playerId, java.util.Set.of()));
            stops.add(TurnStep.END_STEP);
            gd.playerAutoStopSteps.put(playerId, stops);
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        PendingInteraction.CardPick search = gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.cards()).hasSize(3)
                .allMatch(card -> !card.hasType(com.github.laxika.magicalvibes.model.CardType.LAND));

        Card chosen = search.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(chosen);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(chosen.getId(), player1.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(chosen.getId());
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(chosen);
    }

    @Test
    @DisplayName("Does not trigger at your end step without void")
    void doesNotTriggerWithoutVoid() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        enterEndStep();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A land leaving the battlefield does not enable void")
    void landLeavingDoesNotEnableVoid() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, land));
        enterEndStep();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Does not trigger at an opponent's end step")
    void doesNotTriggerDuringOpponentsEndStep() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        enableVoid();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Still heists with an empty hand, offering the lone nonland card")
    void stillHeistsWithEmptyHandAndOnlyOneNonlandCard() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        enableVoid();
        Card stolen = new GrizzlyBears();
        Card land = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player2, List.of(land, stolen));
        enterEndStep();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        PendingInteraction.CardPick search = gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.cards()).containsExactly(stolen);
        harness.handleMultipleCardsChosen(player1, List.of(stolen.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(stolen);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(land);
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(stolen.getId())
                && entry.faceDown());
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castFromExile(player1, stolen.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(stolen.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(stolen);
    }

    @Test
    @DisplayName("Discards even when the library holds only lands, and heists nothing")
    void discardsEvenWhenLibraryContainsOnlyLands() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        enableVoid();
        Card discarded = new Forest();
        Card land = new Forest();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player2, List.of(land));
        enterEndStep();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(land);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Warp can be paid with black mana")
    void warpCanBePaidWithBlackMana() {
        castForWarpCost(ManaColor.BLACK);
    }

    @Test
    @DisplayName("Warp can be paid with red mana")
    void warpCanBePaidWithRedMana() {
        castForWarpCost(ManaColor.RED);
    }

    @Test
    @DisplayName("A warped Axavar heists and is exiled at the end step, then can be cast for its mana cost on a later turn")
    void warpedAxavarHeistsThenIsExiledAndCanBeCastLater() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        Card axavar = castForWarpCost(ManaColor.BLACK);

        // Axavar's trigger and warp's delayed exile share the stack, in either order.
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.CardPick.class) == null) {
            harness.passBothPriorities();
        }
        PendingInteraction.CardPick search = gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        Card stolen = search.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(stolen.getId()));
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(axavar);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(stolen);
        harness.assertNotOnBattlefield(player1, "Axavar, Fate Thief");

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, axavar.getId());
        harness.passBothPriorities();
        enterEndStep();

        harness.assertOnBattlefield(player1, "Axavar, Fate Thief");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The heisted card can still be cast after Axavar leaves the battlefield")
    void heistedCardCanBeCastAfterAxavarLeaves() {
        Permanent axavar = harness.addToBattlefieldAndReturn(player1, new AxavarFateThief());
        enableVoid();
        Card stolen = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player2, List.of(stolen));
        enterEndStep();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(stolen.getId()));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, axavar));

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castFromExile(player1, stolen.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Axavar, Fate Thief");
    }

    @Test
    @DisplayName("The trigger can't target Axavar's controller")
    void cannotTargetItsController() {
        harness.addToBattlefield(player1, new AxavarFateThief());
        enableVoid();
        enterEndStep();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private Card castForWarpCost(ManaColor color) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Card axavar = new AxavarFateThief();
        harness.setHand(player1, List.of(axavar));
        harness.addMana(player1, color, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(axavar.getId()));
        enterEndStep();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(axavar.getId()));
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(axavar.getId())
                && player2.getId().equals(entry.getTargetId()));
        return axavar;
    }

    private void enableVoid() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
    }

    private void enterEndStep() {
        for (var playerId : gd.orderedPlayerIds) {
            var stops = new java.util.HashSet<>(gd.playerAutoStopSteps.getOrDefault(playerId, java.util.Set.of()));
            stops.add(TurnStep.END_STEP);
            gd.playerAutoStopSteps.put(playerId, stops);
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
    }
}
