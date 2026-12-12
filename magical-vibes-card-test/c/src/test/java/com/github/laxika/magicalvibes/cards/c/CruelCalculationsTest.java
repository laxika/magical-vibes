package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.m.MindSculpt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CruelCalculations.class, MindSculpt.class})
class CruelCalculationsTest extends BaseCardTest {

    private void millOpponentSeven() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    private void castCruelCalculations(java.util.UUID targetPlayerId) {
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAndResolveSorcery(player1, 0, targetPlayerId);
    }

    @Test
    @DisplayName("Draws one card for each card put into the target player's graveyard from their library this turn")
    void drawsForEachMilledCard() {
        harness.setHand(player1, List.of(new MindSculpt(), new CruelCalculations()));
        millOpponentSeven();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castCruelCalculations(player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 7);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
    }

    @Test
    @DisplayName("Counts only the targeted player's library-to-graveyard cards")
    void countsOnlyTargetedPlayer() {
        harness.setHand(player1, List.of(new MindSculpt(), new CruelCalculations()));
        millOpponentSeven();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castCruelCalculations(player1.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
    }

    @Test
    @DisplayName("Draws nothing when no cards were put into the target player's graveyard from their library")
    void drawsNothingWithoutMill() {
        harness.setHand(player1, List.of(new CruelCalculations()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castCruelCalculations(player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
    }

    @Test
    @DisplayName("Still counts milled cards that have since left the graveyard")
    void countsCardsThatLeftGraveyard() {
        harness.setHand(player1, List.of(new MindSculpt(), new CruelCalculations()));
        millOpponentSeven();
        gd.playerGraveyards.get(player2.getId()).clear();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castCruelCalculations(player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 7);
    }
}
