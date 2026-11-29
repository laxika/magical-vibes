package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.b.BarbaryApes;
import com.github.laxika.magicalvibes.cards.d.DurkwoodBoars;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Recall.class, BarbaryApes.class, DurkwoodBoars.class})
class RecallTest extends BaseCardTest {

    @Test
    @DisplayName("Discard X cards, then return that many from graveyard to hand, and exile Recall")
    void discardsThenReturnsThenExiles() {
        Card apes = new BarbaryApes();
        harness.setGraveyard(player1, List.of(apes, new DurkwoodBoars()));
        harness.setHand(player1, List.of(new Recall(), new DurkwoodBoars(), new DurkwoodBoars()));
        harness.addMana(player1, ManaColor.BLUE, 3); // {X}{X}{U} with X=1 => 3 mana

        harness.castAndResolveSorcery(player1, 0, 1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        // The discarded card is now in the graveyard too; one card is chosen from the three.
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.cards()).hasSize(3);
        harness.handleMultipleCardsChosen(player1, List.of(apes.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).contains(apes);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
        harness.assertNotInGraveyard(player1, "Recall");
    }

    @Test
    @DisplayName("Returns as many cards as were discarded when X exceeds the hand")
    void returnCountCappedByHandSize() {
        Card apes = new BarbaryApes();
        harness.setGraveyard(player1, List.of(apes));
        harness.setHand(player1, List.of(new Recall(), new DurkwoodBoars(), new BarbaryApes()));
        harness.addMana(player1, ManaColor.BLUE, 7); // X=3 => 7 mana

        harness.castAndResolveSorcery(player1, 0, 3);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }

        // Two cards were discarded, so two of the three graveyard cards are chosen.
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, List.of(apes.getId(), choice.cards().getLast().getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).contains(apes);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
    }

    @Test
    @DisplayName("The returned cards are chosen together and put into the hand at the same time")
    void returnsChosenCardsTogether() {
        Card apes = new BarbaryApes();
        Card boars = new DurkwoodBoars();
        Card otherApes = new BarbaryApes();
        harness.setGraveyard(player1, List.of(apes, boars, otherApes));
        harness.setHand(player1, List.of(new Recall(), new DurkwoodBoars(), new DurkwoodBoars()));
        harness.addMana(player1, ManaColor.BLUE, 5); // X=2 => 5 mana

        harness.castAndResolveSorcery(player1, 0, 2);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }

        // One choice of two cards, not a pick per discarded card (the Recall ruling).
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.cards()).hasSize(5);
        harness.handleMultipleCardsChosen(player1, List.of(apes.getId(), boars.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(apes, boars);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Can return the cards Recall discarded")
    void returnsCardsDiscardedByRecall() {
        harness.setHand(player1, List.of(new Recall(), new BarbaryApes(), new DurkwoodBoars()));
        harness.addMana(player1, ManaColor.BLUE, 5); // X=2 => 5 mana

        harness.castAndResolveSorcery(player1, 0, 2);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }

        // Only the two discarded cards are there, so both return with nothing to choose.
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Barbary Apes", "Durkwood Boars");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
    }

    @Test
    @DisplayName("Still exiles Recall when X is positive but the controller has no cards to discard")
    void positiveXWithEmptyHandStillExilesRecall() {
        harness.setGraveyard(player1, List.of(new BarbaryApes()));
        harness.setHand(player1, List.of(new Recall()));
        harness.addMana(player1, ManaColor.BLUE, 3); // X=1 => 3 mana

        harness.castAndResolveSorcery(player1, 0, 1);

        // Nothing was discarded this way, so nothing returns.
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Barbary Apes");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
        harness.assertNotInGraveyard(player1, "Recall");
    }

    @Test
    @DisplayName("X=0 discards and returns nothing but still exiles Recall")
    void zeroXDiscardsNothing() {
        harness.setGraveyard(player1, List.of(new DurkwoodBoars()));
        harness.setHand(player1, List.of(new Recall(), new BarbaryApes()));
        harness.addMana(player1, ManaColor.BLUE, 1); // X=0 => {U}

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInHand(player1, "Barbary Apes");
        harness.assertInGraveyard(player1, "Durkwood Boars");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
    }

    @Test
    @DisplayName("Returning cards for discarded cards cannot be declined")
    void returningCardsIsMandatory() {
        harness.setGraveyard(player1, List.of(new DurkwoodBoars()));
        harness.setHand(player1, List.of(new Recall(), new BarbaryApes()));
        harness.addMana(player1, ManaColor.BLUE, 3); // X=1 => {X}{X}{U}

        harness.castAndResolveSorcery(player1, 0, 1);
        harness.handleCardChosen(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Recall is on the stack as it resolves, so it can't return itself")
    void cannotReturnItself() {
        harness.setHand(player1, List.of(new Recall(), new BarbaryApes()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 1);
        harness.assertInHand(player1, "Barbary Apes");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        // The discarded card is the only one in the graveyard and returns unasked.
        harness.assertInHand(player1, "Barbary Apes");
        harness.assertNotInHand(player1, "Recall");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Only the controller chooses cards and only their zones are affected")
    void opponentCannotMakeDiscardOrReturnChoices() {
        harness.setGraveyard(player1, List.of(new DurkwoodBoars()));
        harness.setHand(player1, List.of(new Recall(), new BarbaryApes()));
        harness.setHand(player2, List.of(new DurkwoodBoars()));
        harness.setGraveyard(player2, List.of(new BarbaryApes()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 1);

        assertThatThrownBy(() -> harness.handleCardChosen(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.handleCardChosen(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.cards()).hasSize(2);
        Card apes = choice.cards().stream().filter(c -> c.getName().equals("Barbary Apes")).findFirst().orElseThrow();
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(apes.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(apes.getId()));

        harness.assertInHand(player1, "Barbary Apes");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Recall"));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
