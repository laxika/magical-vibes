package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Foresee.class})
class ForeseeTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Casting Foresee puts it on the stack")
    void castingPutsOnStack() {
        Foresee foresee = new Foresee();
        harness.setHand(player1, List.of(foresee));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard()).isSameAs(foresee);
        assertThat(entry.getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    // ===== Resolving =====

    @Test
    @DisplayName("Resolving Foresee enters scry state with 4 cards")
    void resolvingEntersScryState() {
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(4);
    }

    @Test
    @DisplayName("After scry completes, draws two cards")
    void afterScryDrawsTwoCards() {
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        // Complete scry by keeping all on top
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0, 1, 2, 3), List.of()));

        // Hand should have 2 cards (spell left hand, then drew 2)
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        // Deck should have lost 2 cards from draws
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 2);
    }

    @Test
    @DisplayName("Scry reorders top of library before draw")
    void scryReordersBeforeDraw() {
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        List<Card> deck = gd.playerDecks.get(player1.getId());
        Card top0 = deck.get(0);
        Card top1 = deck.get(1);
        Card top2 = deck.get(2);
        Card top3 = deck.get(3);

        harness.castAndResolveSorcery(player1, 0, 0);

        // Reverse the top 4, then draw 2 — should draw what was originally at positions 3 and 2
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(3, 2, 1, 0), List.of()));

        List<Card> hand = gd.playerHands.get(player1.getId());
        assertThat(hand).hasSize(2);
        assertThat(hand.get(0)).isSameAs(top3);
        assertThat(hand.get(1)).isSameAs(top2);
    }

    @Test
    @DisplayName("Scry putting cards on bottom then drawing")
    void scryBottomThenDraw() {
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        List<Card> deck = gd.playerDecks.get(player1.getId());
        Card top0 = deck.get(0);
        Card top1 = deck.get(1);
        Card top2 = deck.get(2);
        Card top3 = deck.get(3);
        Card top4 = deck.get(4);
        Card top5 = deck.get(5);

        harness.castAndResolveSorcery(player1, 0, 0);

        // Put all 4 on bottom, then draw 2 — should draw what was originally at positions 4 and 5
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(), List.of(0, 1, 2, 3)));

        List<Card> hand = gd.playerHands.get(player1.getId());
        assertThat(hand).hasSize(2);
        assertThat(hand.get(0)).isSameAs(top4);
        assertThat(hand.get(1)).isSameAs(top5);
    }

    @Test
    @DisplayName("Scry looks at only the cards available in a short library before drawing")
    void scryUsesOnlyAvailableCards() {
        List<Card> library = gd.playerDecks.get(player1.getId());
        Card top0 = library.get(0);
        Card top1 = library.get(1);
        Card top2 = library.get(2);
        harness.setLibrary(player1, List.of(top0, top1, top2));
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards())
                .containsExactly(top0, top1, top2);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1, 2), List.of()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top0, top1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top2);
        harness.assertInGraveyard(player1, "Foresee");
    }

    @Test
    @DisplayName("Foresee goes to graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        // Complete scry
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0, 1, 2, 3), List.of()));

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Foresee");
    }

    @Test
    @DisplayName("Scry can split and reorder both piles before drawing")
    void scrySplitsAndReordersBothPiles() {
        List<Card> original = List.copyOf(gd.playerDecks.get(player1.getId()).subList(0, 6));
        harness.setLibrary(player1, original);
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(3, 1), List.of(2, 0)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(original.get(3), original.get(1));
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(original.get(4), original.get(5), original.get(2), original.get(0));
        harness.assertInGraveyard(player1, "Foresee");
    }

    @Test
    @DisplayName("Bottoming a two-card library still draws both cards in the chosen order")
    void drawsBottomedCardsFromTwoCardLibrary() {
        List<Card> original = List.copyOf(gd.playerDecks.get(player1.getId()).subList(0, 2));
        harness.setLibrary(player1, original);
        harness.setHand(player1, List.of(new Foresee()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(), List.of(1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(original.get(1), original.get(0));
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Foresee");
    }
}
