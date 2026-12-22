package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Anticipate.class, ColossalDreadmaw.class, Shock.class, Plains.class})
class AnticipateTest extends BaseCardTest {

    private void addMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    @Test
    @DisplayName("Chosen card goes to hand, the other two go to the bottom in the chosen order")
    void chosenCardToHandRestToBottom() {
        Card dreadmaw = new ColossalDreadmaw();
        Card shock = new Shock();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(dreadmaw, shock, plains));
        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);

        GameData gd = harness.getGameData();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(shock);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class).cards()).hasSize(2);

        harness.getGameService().handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        List<Card> deck = gd.playerDecks.get(player1.getId());
        assertThat(deck).containsSubsequence(plains, dreadmaw);
        assertThat(deck.getLast()).isSameAs(dreadmaw);
        harness.assertInGraveyard(player1, "Anticipate");
    }

    @Test
    @DisplayName("Exactly one card must be chosen: choosing none or two is rejected and the choice stays open")
    void mustChooseExactlyOneCard() {
        Card dreadmaw = new ColossalDreadmaw();
        Card shock = new Shock();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(dreadmaw, shock, plains));
        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(dreadmaw.getId(), shock.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleMultipleCardsChosen(player1, List.of(plains.getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
    }

    @Test
    @DisplayName("The cards looked at are never revealed in the game log")
    void doesNotRevealCards() {
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(new ColossalDreadmaw(), shock, new Plains()));
        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardOrder(List.of(0, 1)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        assertThat(gameLogContains("Shock")).isFalse();
        assertThat(gameLogContains("Colossal Dreadmaw")).isFalse();
        assertThat(gameLogContains("Plains")).isFalse();
    }

    @Test
    @DisplayName("Only one card left in library: it goes to hand with no reorder")
    void singleCardLibrary() {
        GameData gd = harness.getGameData();
        Card only = new ColossalDreadmaw();
        harness.setLibrary(player1, List.of(only));

        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(only);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With an empty library Anticipate does nothing")
    void emptyLibrary() {
        GameData gd = harness.getGameData();
        harness.setLibrary(player1, List.of());

        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Anticipate");
    }

    @Test
    @DisplayName("Two cards in library: choose one and automatically bottom the other")
    void twoCardLibrary() {
        Card shock = new Shock();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(shock, plains));
        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(plains.getId()));

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(plains);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Anticipate");
    }

    @Test
    @DisplayName("Only the top three are considered and the rest are bottomed below untouched cards")
    void preservesUnseenCardsAndBottomOrder() {
        Card dreadmaw = new ColossalDreadmaw();
        Card shock = new Shock();
        Card plains = new Plains();
        Card unseenFirst = new Plains();
        Card unseenSecond = new Shock();
        harness.setLibrary(player1, List.of(dreadmaw, shock, plains, unseenFirst, unseenSecond));
        harness.setHand(player1, List.of(new Anticipate()));
        addMana();

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(dreadmaw.getId()));

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(dreadmaw);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unseenFirst, unseenSecond);
        harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(unseenFirst, unseenSecond, plains, shock);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Anticipate");
    }
}
