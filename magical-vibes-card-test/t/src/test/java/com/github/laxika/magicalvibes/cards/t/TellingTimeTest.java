package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TellingTime.class, GrizzlyBears.class})
class TellingTimeTest extends BaseCardTest {

    private void castAndResolveTellingTime() {
        harness.castFromHand(player1, new TellingTime(), "{1}{U}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Casting Telling Time puts it on the stack")
    void castingPutsOnStack() {
        TellingTime spell = new TellingTime();
        harness.castFromHand(player1, spell, "{1}{U}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(entry.getCard()).isSameAs(spell);
        assertThat(entry.getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Resolving asks which of the top three cards goes to hand, top and bottom")
    void resolvingAsksForTheDistribution() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        var choice = gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.cards()).hasSize(3);
        assertThat(choice.destinations()).containsExactly(
                LookDestination.HAND, LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY);
    }

    @Test
    @DisplayName("Telling Time goes to graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        // The spell only reaches the graveyard once its resolution finishes
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1, 2)));

        harness.assertInGraveyard(player1, "Telling Time");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Choosing distributes cards to hand, top, and bottom correctly")
    void choosingDistributesCardsCorrectly() {
        GameData gd = harness.getGameData();
        List<Card> deck = gd.playerDecks.get(player1.getId());
        Card originalTop0 = deck.get(0);
        Card originalTop1 = deck.get(1);
        Card originalTop2 = deck.get(2);
        int originalDeckSize = deck.size();

        castAndResolveTellingTime();

        // Choose: card 1 to hand, card 0 to top, card 2 to bottom
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(1, 0, 2)));

        // Hand should contain the chosen card
        assertThat(gd.playerHands.get(player1.getId())).contains(originalTop1);

        // Top of library should be the chosen top card
        assertThat(deck.get(0)).isSameAs(originalTop0);

        // Bottom of library should be the remaining card
        assertThat(deck.get(deck.size() - 1)).isSameAs(originalTop2);

        // Deck size should be original minus 1 (one card went to hand, two back to deck)
        assertThat(deck).hasSize(originalDeckSize - 1);
    }

    @Test
    @DisplayName("Choosing first card for hand and last for top works correctly")
    void choosingFirstForHandLastForTop() {
        GameData gd = harness.getGameData();
        List<Card> deck = gd.playerDecks.get(player1.getId());
        Card originalTop0 = deck.get(0);
        Card originalTop1 = deck.get(1);
        Card originalTop2 = deck.get(2);

        castAndResolveTellingTime();

        // Choose: card 0 to hand, card 2 to top, card 1 to bottom
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 2, 1)));

        assertThat(gd.playerHands.get(player1.getId())).contains(originalTop0);
        assertThat(deck.get(0)).isSameAs(originalTop2);
        assertThat(deck.get(deck.size() - 1)).isSameAs(originalTop1);
    }

    @Test
    @DisplayName("Choosing clears awaiting state")
    void choosingClearsAwaitingState() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1, 2)));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class)).isNull();
    }

    @Test
    @DisplayName("With 2 cards in library, one goes to hand and one to top")
    void twoCardsInLibrary() {
        GameData gd = harness.getGameData();
        Card cardA = new GrizzlyBears();
        Card cardB = new GrizzlyBears();
        harness.setLibrary(player1, List.of(cardA, cardB));
        List<Card> deck = gd.playerDecks.get(player1.getId());

        castAndResolveTellingTime();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LookedAtCardsDistribution.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class).cards()).hasSize(2);

        // Choose cardA for hand, cardB for top
        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1)));

        assertThat(gd.playerHands.get(player1.getId())).contains(cardA);
        assertThat(deck.get(0)).isSameAs(cardB);
        // No card should go to bottom — deck has exactly 1 card
        assertThat(deck).hasSize(1);
    }

    @Test
    @DisplayName("With 1 card in library, it automatically goes to hand")
    void oneCardInLibrary() {
        GameData gd = harness.getGameData();
        Card singleCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(singleCard));

        castAndResolveTellingTime();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(singleCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("looks at the top card"));
    }

    @Test
    @DisplayName("With empty library, nothing happens")
    void emptyLibrary() {
        GameData gd = harness.getGameData();
        harness.setLibrary(player1, List.of());

        castAndResolveTellingTime();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("library is empty"));
    }

    @Test
    @DisplayName("Rejects one card named for two destinations")
    void rejectsSameIndex() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThatThrownBy(() -> harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardDistribution(List.of(1, 1, 0)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one destination");
    }

    @Test
    @DisplayName("Rejecting a choice leaves the pending choice available")
    void rejectsChoiceWithoutClearingPendingInteraction() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThatThrownBy(() -> harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardDistribution(List.of(0, 0, 1)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one destination");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class)).isNotNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Rejects an out-of-range card index")
    void rejectsOutOfRangeIndex() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThatThrownBy(() -> harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardDistribution(List.of(5, 0, 1)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid card index");
        assertThatThrownBy(() -> harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardDistribution(List.of(0, -1, 1)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid card index");
    }

    @Test
    @DisplayName("Rejects an answer that leaves a looked-at card without a destination")
    void rejectsAnswerMissingACard() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThatThrownBy(() -> harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardDistribution(List.of(0, 1)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one card for each");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LookedAtCardsDistribution.class)).isNotNull();
    }

    @Test
    @DisplayName("Rejects wrong player responding")
    void rejectsWrongPlayer() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThatThrownBy(() ->
                harness.getGameService().handleInteractionAnswer(gd, player2, new InteractionAnswer.CardDistribution(List.of(0, 1, 2)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not your turn");
    }

    @Test
    @DisplayName("Rejects a distribution answer when none is asked")
    void rejectsWhenNotAwaiting() {
        GameData gd = harness.getGameData();
        assertThatThrownBy(() ->
                harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1, 2)))
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not awaiting");
    }

    @Test
    @DisplayName("Game log records looking at cards and distributing them")
    void gameLogRecordsActions() {
        castAndResolveTellingTime();

        GameData gd = harness.getGameData();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("looks at the top") && log.contains("3"));

        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1, 2)));
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("puts one card into their hand") && log.contains("on the bottom"));
    }

    @Test
    @DisplayName("Game log for 2-card case does not mention bottom")
    void gameLogTwoCardCase() {
        GameData gd = harness.getGameData();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        castAndResolveTellingTime();

        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(0, 1)));
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log ->
                log.contains("puts one card into their hand") && log.contains("on top of their library")
                        && !log.contains("bottom"));
    }

    @Test
    @DisplayName("Cards below the top three keep their order")
    void preservesUnexaminedLibraryOrder() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        Card fourth = new GrizzlyBears();
        Card fifth = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second, third, fourth, fifth));

        castAndResolveTellingTime();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardDistribution(List.of(2, 1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(third);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second, fourth, fifth, first);
        harness.assertInGraveyard(player1, "Telling Time");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The non-active caster chooses cards from their own library")
    void nonActiveCasterUsesOwnLibrary() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        List<Card> activePlayerLibrary = List.copyOf(gd.playerDecks.get(player1.getId()));
        List<Card> activePlayerHand = List.copyOf(gd.playerHands.get(player1.getId()));
        harness.setLibrary(player2, List.of(first, second, third));

        harness.castFromHand(player2, new TellingTime(), "{1}{U}");
        harness.passBothPriorities();

        PendingInteraction.LookedAtCardsDistribution choice = gd.interaction
                .activeInteraction(PendingInteraction.LookedAtCardsDistribution.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactly(first, second, third);
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardDistribution(List.of(0, 2, 1)));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(first);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(third, second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(activePlayerLibrary);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(activePlayerHand);
        harness.assertInGraveyard(player2, "Telling Time");
        assertThat(gd.stack).isEmpty();
    }
}

