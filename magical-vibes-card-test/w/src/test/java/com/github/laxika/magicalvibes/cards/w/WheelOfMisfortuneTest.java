package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LaboratoryManiac;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WheelOfMisfortune.class, GrizzlyBears.class})
class WheelOfMisfortuneTest extends BaseCardTest {

    @Test
    void highestNumberPlayerTakesDamageAndOtherPlayersDiscardAndDrawSeven() {
        Card player1Discarded = new GrizzlyBears();
        Card player2Kept = new GrizzlyBears();
        List<Card> player1Draws = cards(7);
        harness.setHand(player1, List.of(new WheelOfMisfortune(), player1Discarded));
        harness.setHand(player2, List.of(player2Kept));
        harness.setLibrary(player1, player1Draws);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();

        harness.handleXValueChosen(player1, 5);
        harness.handleXValueChosen(player2, 2);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(player1Draws);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(player2Kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(player1Discarded);
    }

    @Test
    void zeroIsAllowedAndPlayersTiedForLowestKeepTheirHands() {
        Card player1Kept = new GrizzlyBears();
        Card player2Discarded = new GrizzlyBears();
        List<Card> player2Draws = cards(7);
        harness.setHand(player1, List.of(new WheelOfMisfortune(), player1Kept));
        harness.setHand(player2, List.of(player2Discarded));
        harness.setLibrary(player2, player2Draws);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 0 and");
        harness.handleXValueChosen(player1, 0);
        harness.handleXValueChosen(player2, 2);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(player1Kept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyElementsOf(player2Draws);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(player2Discarded);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void tiedLowestPlayersAreBothExemptFromDiscardAndDraw() {
        Card player1Kept = new GrizzlyBears();
        Card player2Kept = new GrizzlyBears();
        harness.setHand(player1, List.of(new WheelOfMisfortune(), player1Kept));
        harness.setHand(player2, List.of(player2Kept));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();

        harness.handleXValueChosen(player1, 3);
        harness.handleXValueChosen(player2, 3);

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(player1Kept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(player2Kept);
    }

    @Test
    void bothPlayersChoosingZeroTakeNoDamageAndKeepTheirHands() {
        Card player1Kept = new GrizzlyBears();
        Card player2Kept = new GrizzlyBears();
        harness.setHand(player1, List.of(new WheelOfMisfortune(), player1Kept));
        harness.setHand(player2, List.of(player2Kept));
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 0);
        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(player1Kept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(player2Kept);
        assertThat(gd.gameResult).isNull();
    }

    @Test
    void firstChoiceDoesNotDealDamageOrChangeHandsBeforeSecondChoice() {
        Card kept = new GrizzlyBears();
        List<Card> draws = cards(7);
        harness.setHand(player1, List.of(new WheelOfMisfortune(), kept));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, draws);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 5);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(draws);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);

        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 15);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(draws);
    }

    @Test
    void playerWithEmptyHandStillDrawsSevenWhenNotLowest() {
        List<Card> draws = cards(7);
        harness.setHand(player1, List.of(new WheelOfMisfortune()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, draws);
        harness.setLife(player1, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 19);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(draws);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    void lethalDamageDoesNotSkipDiscardingAndDrawingBeforeResolutionEnds() {
        Card discarded = new GrizzlyBears();
        List<Card> draws = cards(7);
        harness.setHand(player1, List.of(new WheelOfMisfortune(), discarded));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, draws);
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 5);
        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 0);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(draws);
        assertThat(gd.gameResult).isEqualTo(GameEventFact.GameResult.WIN);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    void insufficientLibraryDrawsAvailableCardsThenLoses() {
        Card discarded = new GrizzlyBears();
        List<Card> draws = cards(3);
        harness.setHand(player1, List.of(new WheelOfMisfortune(), discarded));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, draws);
        harness.setLife(player1, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 19);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(draws);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.gameResult).isEqualTo(GameEventFact.GameResult.WIN);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed(LaboratoryManiac.class)
    @DisplayName("A player it deals lethal damage still draws and wins with Laboratory Maniac before losing")
    void lethalDamageDoesNotEndTheGameBeforeTheDraw() {
        harness.addToBattlefield(player1, new LaboratoryManiac());
        harness.setHand(player1, List.of(new WheelOfMisfortune()));
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 5);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 5);
        harness.handleXValueChosen(player2, 0);

        assertThat(gd.gameResult).isEqualTo(GameEventFact.GameResult.WIN);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Everyone tied for the highest number is dealt that much; all but the lowest discard and draw (its ruling)")
    void threePlayersTiedForHighest() {
        Player player3 = seatThirdPlayer();
        List<Card> draws2 = cards(7);
        List<Card> draws3 = cards(7);
        Card kept = new GrizzlyBears();
        harness.setHand(player1, List.of(new WheelOfMisfortune(), kept));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, draws2);
        harness.setLibrary(player3, draws3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castWheelOfMisfortune();
        harness.handleXValueChosen(player1, 4);
        harness.handleXValueChosen(player2, 7);
        harness.handleXValueChosen(player3, 7);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 13);
        harness.assertLife(player3, 13);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyElementsOf(draws2);
        assertThat(gd.playerHands.get(player3.getId())).containsExactlyElementsOf(draws3);
    }

    /** Seats a third player last, so turn order is player 1, player 2, then the third player. */
    private Player seatThirdPlayer() {
        UUID player3Id = UUID.randomUUID();
        Player player3 = new Player(player3Id, "Charlie");
        gd.playerIds.add(player3Id);
        gd.orderedPlayerIds.add(player3Id);
        gd.playerNames.add("Charlie");
        gd.playerIdToName.put(player3Id, "Charlie");
        gd.playerDecks.put(player3Id, new ArrayList<>());
        gd.playerHands.put(player3Id, new ArrayList<>());
        gd.playerBattlefields.put(player3Id, new ArrayList<>());
        gd.playerGraveyards.put(player3Id, new ArrayList<>());
        gd.playerCommandZones.put(player3Id, new ArrayList<>());
        gd.playerManaPools.put(player3Id, new ManaPool());
        gd.playerLifeTotals.put(player3Id, 20);
        harness.getSessionManager().registerPlayer(new FakeConnection("conn-3"), player3Id, "Charlie");
        return player3;
    }

    private void castWheelOfMisfortune() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
    }

    private List<Card> cards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }
}
