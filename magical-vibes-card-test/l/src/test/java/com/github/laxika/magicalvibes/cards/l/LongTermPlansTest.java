package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.a.AvenFarseer;
import com.github.laxika.magicalvibes.cards.b.BrainFreeze;
import com.github.laxika.magicalvibes.cards.w.WipeClean;
import com.github.laxika.magicalvibes.cards.z.ZealousInquisitor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LongTermPlans.class, AvenFarseer.class, WipeClean.class, ZealousInquisitor.class,
        BrainFreeze.class})
class LongTermPlansTest extends BaseCardTest {

    @Test
    @DisplayName("Searches for any card and puts it third from the top")
    void searchesForCardAndPutsItThirdFromTop() {
        Card firstCard = new AvenFarseer();
        Card secondCard = new WipeClean();
        Card chosenCard = new ZealousInquisitor();
        Card fourthCard = new BrainFreeze();
        harness.setLibrary(player1, List.of(firstCard, secondCard, chosenCard, fourthCard));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().reveals()).isFalse();
        assertThat(search.params().canFailToFind()).isFalse();

        int chosenIndex = search.params().cards().indexOf(chosenCard);
        assertThat(chosenIndex).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, chosenIndex);

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library.get(2).getId()).isEqualTo(chosenCard.getId());
        assertThat(library.get(3).getId()).isNotEqualTo(chosenCard.getId());
        assertThat(library).extracting(Card::getId)
                .containsExactlyInAnyOrder(firstCard.getId(), secondCard.getId(), chosenCard.getId(),
                        fourthCard.getId());
    }

    @Test
    @DisplayName("Puts the searched card on the bottom when fewer than three cards remain")
    void putsCardOnBottomWhenLibraryIsShort() {
        Card firstCard = new AvenFarseer();
        Card chosenCard = new ZealousInquisitor();
        harness.setLibrary(player1, List.of(firstCard, chosenCard));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        int chosenIndex = search.params().cards().indexOf(chosenCard);
        harness.handleCardChosen(player1, chosenIndex);

        assertThat(gd.playerDecks.get(player1.getId()).get(1).getId()).isEqualTo(chosenCard.getId());
    }

    @Test
    @DisplayName("Can search for a noncreature card in the controller's library")
    void searchesForNoncreatureWithoutChangingOpponentsLibrary() {
        Card chosenCard = new WipeClean();
        Card firstCard = new AvenFarseer();
        Card secondCard = new ZealousInquisitor();
        Card opponentCard = new BrainFreeze();
        harness.setLibrary(player1, List.of(chosenCard, firstCard, secondCard));
        harness.setLibrary(player2, List.of(opponentCard));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        harness.handleCardChosen(player1, search.params().cards().indexOf(chosenCard));

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(chosenCard.getId(), firstCard.getId(), secondCard.getId());
        assertThat(gd.playerDecks.get(player1.getId()).get(2).getId()).isEqualTo(chosenCard.getId());
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getId)
                .containsExactly(opponentCard.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Keeps the chosen card as the only card in a one-card library")
    void searchesOneCardLibrary() {
        Card chosenCard = new WipeClean();
        harness.setLibrary(player1, List.of(chosenCard));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        harness.handleCardChosen(player1, search.params().cards().indexOf(chosenCard));

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(chosenCard.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Completes without a choice when the library is empty")
    void completesWithoutChoiceWhenLibraryIsEmpty() {
        harness.setLibrary(player1, List.of());
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The opponent isn't told which card was put third from the top")
    void chosenCardStaysHidden() {
        Card first = new AvenFarseer();
        Card chosen = new WipeClean();
        harness.setLibrary(player1, List.of(first, chosen, new AvenFarseer(), new AvenFarseer()));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerDecks.get(player1.getId()).get(2)).isSameAs(chosen);
        assertHiddenFrom(player2, first, chosen);
        assertThat(gameLogContains("third from the top")).isTrue();
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Under Opposition Agent the card found is exiled and the library keeps the others")
    void oppositionAgentExilesTheFoundCard() {
        harness.addToBattlefield(player2, new OppositionAgent());
        Card first = new AvenFarseer();
        Card chosen = new WipeClean();
        harness.setLibrary(player1, List.of(first, chosen));
        harness.castFromHand(player1, new LongTermPlans(), "{2}{U}");
        harness.passBothPriorities();

        harness.handleCardChosen(player2, 1);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(first);
    }
}
