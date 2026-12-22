package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BadDeal.class, Forest.class})
class BadDealTest extends BaseCardTest {

    @Test
    @DisplayName("Draws two, makes each opponent discard two, and makes each player lose 2 life")
    void resolvesAllEffects() {
        harness.setHand(player1, List.of(new BadDeal()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);

        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Bad Deal");
    }

    @Test
    @DisplayName("An opponent with one card discards it and both players still lose life")
    void opponentDiscardsOnlyAvailableCard() {
        harness.setHand(player1, List.of(new BadDeal(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Bad Deal");
    }

    @Test
    @DisplayName("An empty opposing hand does not prevent drawing or life loss")
    void resolvesWithEmptyOpposingHand() {
        harness.setHand(player1, List.of(new BadDeal()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Bad Deal");
    }

    @Test
    @CardUsed({Shock.class, Swamp.class})
    @DisplayName("The opponent chooses which two cards to discard, and both are discarded together before life is lost")
    void opponentChoosesCardsDiscardedTogether() {
        Shock firstChoice = new Shock();
        Forest kept = new Forest();
        Swamp secondChoice = new Swamp();
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(firstChoice, kept, secondChoice));
        castBadDeal();

        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.handleCardChosen(player2, gd.playerHands.get(player2.getId()).indexOf(secondChoice));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(firstChoice, secondChoice);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The game is a draw when the life loss brings both players to 0")
    void lethalLifeLossForBothPlayersIsADraw() {
        harness.setLife(player1, 2);
        harness.setLife(player2, 2);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of());
        castBadDeal();

        harness.assertLife(player1, 0);
        harness.assertLife(player2, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isNull();
    }

    @Test
    @DisplayName("A caster who can't draw the second card loses only after the discard and life loss")
    void drawingFromEmptyLibraryLosesAfterResolution() {
        Forest drawn = new Forest();
        Forest discarded = new Forest();
        harness.setLibrary(player1, List.of(drawn));
        harness.setHand(player2, List.of(discarded));
        castBadDeal();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed({LibraryOfLeng.class})
    @DisplayName("An opponent with Library of Leng may let the discarded card go to their graveyard")
    void opponentMayDeclineLibraryOfLeng() {
        Forest discarded = new Forest();
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(discarded));
        castBadDeal();

        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(discarded);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed({LibraryOfLeng.class, Shock.class})
    @DisplayName("A card Library of Leng puts on top of the library isn't named in the game log")
    void libraryOfLengDiscardIsNotNamedInLog() {
        Shock discarded = new Shock();
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(discarded));
        castBadDeal();
        int logSizeBeforeDiscard = gd.gameLog.size();

        harness.handleCardChosen(player2, 0);
        // The replacement is optional, so accept it if it is offered.
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player2, true);
        }

        assertThat(gd.playerDecks.get(player2.getId()).getFirst()).isSameAs(discarded);
        assertThat(gd.gameLog.subList(logSizeBeforeDiscard, gd.gameLog.size()))
                .noneMatch(entry -> entry.plainText().contains("Shock"));
    }

    private void castBadDeal() {
        harness.setHand(player1, List.of(new BadDeal()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
    }
}
