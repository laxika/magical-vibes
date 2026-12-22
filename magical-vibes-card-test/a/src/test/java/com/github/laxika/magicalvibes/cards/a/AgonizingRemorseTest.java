package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Peek;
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

@CardUsed({AgonizingRemorse.class, Forest.class, GrizzlyBears.class, Peek.class})
class AgonizingRemorseTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the chosen nonland card from the opponent's hand, then you lose 1 life")
    void choosesANonlandFromHandAndExilesItThenYouLoseLife() {
        Card land = new Forest();
        Card handCard = new GrizzlyBears();
        Card graveyardCard = new Peek();
        harness.setHand(player2, List.of(land, handCard));
        harness.setGraveyard(player2, List.of(graveyardCard));
        int lifeBefore = gd.getLife(player1.getId());

        castAgonizingRemorse();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(handCard.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(handCard);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(land);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Can exile a nonland card from the opponent's graveyard")
    void canChooseANonlandFromTheTargetGraveyard() {
        Card land = new Forest();
        Card graveyardCard = new Peek();
        harness.setHand(player2, List.of(land));
        harness.setGraveyard(player2, List.of(graveyardCard));

        castAgonizingRemorse();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(graveyardCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Doesn't let you cast the exiled card")
    void doesNotGrantPermissionToCastTheExiledCard() {
        Card exiledCard = new GrizzlyBears();
        harness.setHand(player2, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(exiledCard));

        castAgonizingRemorse();
        harness.handleMultipleCardsChosen(player1, List.of(exiledCard.getId()));

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, exiledCard.getId(), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
    }

    @Test
    @DisplayName("Can target only an opponent")
    void cannotTargetYourself() {
        harness.setHand(player1, List.of(new AgonizingRemorse()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .hasMessageContaining("opponent");
    }

    private void castAgonizingRemorse() {
        harness.setHand(player1, List.of(new AgonizingRemorse()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("Can exile a land card from the graveyard instead of a nonland card from the hand")
    void canChooseALandFromGraveyardInsteadOfANonlandFromHand() {
        Card handCard = new GrizzlyBears();
        Card graveyardLand = new Forest();
        harness.setHand(player2, List.of(handCard));
        harness.setGraveyard(player2, List.of(graveyardLand));
        int lifeBefore = gd.getLife(player1.getId());
        int opponentLifeBefore = gd.getLife(player2.getId());

        castAgonizingRemorse();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardLand.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(graveyardLand);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(handCard);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore);
    }

    @Test
    @DisplayName("With an empty hand, the only graveyard card is exiled even if it is a land")
    void mustExileTheOnlyGraveyardCardEvenWhenItIsALand() {
        Card graveyardLand = new Forest();
        harness.setHand(player2, List.of());
        harness.setGraveyard(player2, List.of(graveyardLand));

        castAgonizingRemorse();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardLand.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(graveyardLand);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("You still lose 1 life when there is no card to choose")
    void stillLosesLifeWhenOnlyLandsAreInHandAndGraveyardIsEmpty() {
        Card handLand = new Forest();
        harness.setHand(player2, List.of(handLand));
        harness.setGraveyard(player2, List.of());
        int lifeBefore = gd.getLife(player1.getId());

        castAgonizingRemorse();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(handLand);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("The hand is revealed and no life is lost until a card is chosen")
    void revealsHandAndLosesLifeOnlyAfterTheChoice() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, List.of(handCard));
        harness.setGraveyard(player2, List.of());
        int lifeBefore = gd.getLife(player1.getId());

        castAgonizingRemorse();

        assertThat(gameLogContains("reveals their hand:")).isTrue();
        harness.assertLife(player1, lifeBefore);
        harness.handleMultipleCardsChosen(player1, List.of(handCard.getId()));
        harness.assertLife(player1, lifeBefore - 1);
    }

    @Test
    @DisplayName("Can't choose a card from your own graveyard")
    void cannotChooseACardFromYourOwnGraveyard() {
        Card ownCard = new Peek();
        Card opponentCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setHand(player2, List.of());
        harness.setGraveyard(player2, List.of(opponentCard));

        castAgonizingRemorse();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownCard);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(opponentCard);
    }

    @Test
    @DisplayName("Can't choose a land card from the hand or decline to choose an available card")
    void cannotChooseALandFromHandOrDeclineAnAvailableNonland() {
        Card handLand = new Forest();
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, List.of(handLand, handCard));
        harness.setGraveyard(player2, List.of());

        castAgonizingRemorse();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(handLand.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(handCard.getId()));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(handLand);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(handCard);
    }
}
