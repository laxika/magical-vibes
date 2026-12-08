package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BindingNegotiation.class, Forest.class})
class BindingNegotiationTest extends BaseCardTest {

    @Test
    @DisplayName("Chooses a nonland card for the opponent to discard")
    void choosesNonlandCardToDiscard() {
        harness.setHand(player2, List.of(new BindingNegotiation(), new Forest()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class)
                .validIndices()).containsExactly(0);

        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player2, "Binding Negotiation");
        harness.assertInHand(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining the hand choice offers a face-up exiled card")
    void decliningChoiceOffersFaceUpExiledCard() {
        harness.setHand(player2, List.of(new BindingNegotiation()));
        harness.setExile(player2, List.of(new BindingNegotiation()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        assertThat(harness.promptText(player1)).isEqualTo("You may choose a face-up exiled card they own.");
        UUID exiledCardId = gd.exiledCards.getFirst().card().getId();

        harness.handleMultipleCardsChosen(player1, List.of(exiledCardId));

        harness.assertInGraveyard(player2, "Binding Negotiation");
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("No nonland card in hand still offers the face-up exile choice")
    void noNonlandCardStillOffersFaceUpExileChoice() {
        harness.setHand(player2, List.of(new Forest()));
        harness.setExile(player2, List.of(new BindingNegotiation()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
    }

    @Test
    @DisplayName("Discarding a card does not also offer the exile choice")
    void discardingDoesNotAlsoOfferExileChoice() {
        harness.setHand(player2, List.of(new BindingNegotiation()));
        harness.setExile(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player2, "Binding Negotiation");
        assertThat(gd.exiledCards).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("May decline both choices")
    void mayDeclineBothChoices() {
        harness.setHand(player2, List.of(new BindingNegotiation()));
        harness.setExile(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, -1);
        harness.handleMultipleCardsChosen(player1, List.of());

        harness.assertInHand(player2, "Binding Negotiation");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An empty hand allows putting an exiled land into the graveyard")
    void emptyHandAllowsPuttingExiledLandIntoGraveyard() {
        harness.setHand(player2, List.of());
        Forest land = new Forest();
        harness.setExile(player2, List.of(land));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));

        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The exile choice excludes face-down cards and cards the caster owns")
    void exileChoiceExcludesFaceDownCardsAndCardsOwnedByCaster() {
        harness.setHand(player2, List.of());
        Forest eligible = new Forest();
        Forest hidden = new Forest();
        Forest ownCard = new Forest();
        harness.setExile(player2, List.of(eligible));
        gd.addToExile(player2.getId(), hidden, null, true);
        harness.setExile(player1, List.of(ownCard));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                .cards()).extracting(Card::getId).containsExactly(eligible.getId());
        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));

        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .containsExactlyInAnyOrder(hidden.getId(), ownCard.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("No hand and no eligible exiled card finishes without a choice")
    void noHandOrEligibleExiledCardsFinishesWithoutChoice() {
        harness.setHand(player2, List.of());
        gd.addToExile(player2.getId(), new Forest(), null, true);
        harness.setExile(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(2);
    }

    @Test
    @DisplayName("Cannot target its caster")
    void cannotTargetCaster() {
        harness.setHand(player1, List.of(new BindingNegotiation()));
        addBindingNegotiationMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    private void addBindingNegotiationMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
