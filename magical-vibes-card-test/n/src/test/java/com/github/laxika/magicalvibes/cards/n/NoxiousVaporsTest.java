package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.ForsakenCity;
import com.github.laxika.magicalvibes.cards.g.GaeasMight;
import com.github.laxika.magicalvibes.cards.g.Gainsay;
import com.github.laxika.magicalvibes.cards.m.MorgueToad;
import com.github.laxika.magicalvibes.cards.s.SamitePilgrim;
import com.github.laxika.magicalvibes.cards.s.StarCompass;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NoxiousVapors.class, Gainsay.class, GaeasMight.class, MorgueToad.class,
        ForsakenCity.class, StarCompass.class, SamitePilgrim.class, Terminate.class, DryadArbor.class})
class NoxiousVaporsTest extends BaseCardTest {

    @Test
    @DisplayName("Keeps one card of each color, a multicolored card standing for each of its colors")
    void keepsOneCardForEachColorAndAllowsMulticoloredCardToFillSeveralChoices() {
        Card multicolored = new Terminate();
        Card blue = new Gainsay();
        Card extraBlack = new MorgueToad();
        Card extraWhite = new SamitePilgrim();
        Card green = new GaeasMight();
        Card colorless = new StarCompass();
        Card land = new ForsakenCity();
        castWithHands(List.of(multicolored, blue, extraBlack, extraWhite, green, colorless, land),
                List.of(new Gainsay(), new ForsakenCity()));

        // White, blue and green have one card each and are kept unasked; black offers Terminate and Morgue Toad.
        assertOffered(player1, multicolored, extraBlack);
        choose(player1, multicolored);

        // Terminate is the only red card, so it is kept for red too; player 2's lone blue card is kept unasked.
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gameLogContains(player1.getUsername() + " reveals their hand")).isTrue();
        assertThat(gameLogContains(player2.getUsername() + " reveals their hand")).isTrue();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Terminate", "Gainsay", "Samite Pilgrim", "Gaea's Might", "Forsaken City");
        harness.assertInGraveyard(player1, "Morgue Toad");
        harness.assertInGraveyard(player1, "Star Compass");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Gainsay", "Forsaken City");
    }

    @Test
    @DisplayName("Colorless nonland cards are discarded and lands kept without a choice")
    void discardsColorlessNonlandsAndKeepsLandsWithoutAChoice() {
        castWithHands(List.of(new StarCompass(), new ForsakenCity()), List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Forsaken City");
        harness.assertInGraveyard(player1, "Star Compass");
    }

    @Test
    @DisplayName("The nonactive player discards the nonland cards they didn't choose")
    void discardsUnchosenNonlandsFromTheNonactivePlayersHand() {
        Card kept = new Gainsay();
        Card discarded = new Gainsay();
        castWithHands(List.of(), List.of(kept, discarded, new ForsakenCity()));

        assertOffered(player2, kept, discarded);
        choose(player2, kept);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Gainsay", "Forsaken City");
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A colored land can be chosen for its color instead of a nonland card")
    void canChooseAColoredLandInsteadOfKeepingAGreenNonland() {
        Card land = new DryadArbor();
        Card green = new GaeasMight();
        castWithHands(List.of(land, green), List.of());

        assertOffered(player1, land, green);
        choose(player1, land);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(green);
    }

    @Test
    @DisplayName("Different multicolored cards can be chosen for black and for red")
    void canChooseDifferentMulticoloredCardsForBlackAndRed() {
        Card blackChoice = new Terminate();
        Card redChoice = new Terminate();
        Card discarded = new MorgueToad();
        castWithHands(List.of(blackChoice, redChoice, discarded), List.of());

        assertOffered(player1, blackChoice, redChoice, discarded);
        choose(player1, blackChoice);
        assertOffered(player1, blackChoice, redChoice);
        choose(player1, redChoice);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(blackChoice, redChoice);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
    }

    @Test
    @DisplayName("The card chosen for black can be chosen again for red, discarding the other one")
    void canChooseTheSameMulticoloredCardForBlackAndRed() {
        Card kept = new Terminate();
        Card discarded = new Terminate();
        castWithHands(List.of(kept, discarded), List.of());

        choose(player1, kept);
        assertOffered(player1, kept, discarded);
        choose(player1, kept);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
    }

    @Test
    @DisplayName("No card is discarded until every player has chosen")
    void waitsForBothPlayersChoicesBeforeDiscardingAnyCards() {
        Card firstKept = new Gainsay();
        Card firstDiscarded = new Gainsay();
        Card secondKept = new Gainsay();
        Card secondDiscarded = new Gainsay();
        castWithHands(List.of(firstKept, firstDiscarded), List.of(secondKept, secondDiscarded));

        choose(player1, firstKept);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstKept, firstDiscarded);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(secondKept, secondDiscarded);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(firstDiscarded);
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(secondDiscarded);

        choose(player2, secondDiscarded);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstKept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(secondDiscarded);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(firstDiscarded);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(secondKept);
    }

    private void castWithHands(List<Card> casterHand, List<Card> opponentHand) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        List<Card> hand = new java.util.ArrayList<>();
        hand.add(new NoxiousVapors());
        hand.addAll(casterHand);
        harness.setHand(player1, hand);
        harness.setHand(player2, opponentHand);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    private void assertOffered(Player player, Card... cards) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        assertThat(choice.cards()).containsExactlyInAnyOrder(cards);
    }

    private void choose(Player player, Card card) {
        harness.handleMultipleCardsChosen(player, List.of(card.getId()));
    }
}
