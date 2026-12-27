package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BrainFreeze;
import com.github.laxika.magicalvibes.cards.w.WipeClean;
import com.github.laxika.magicalvibes.cards.z.ZealousInquisitor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AssembleTheTeam.class, AvenFarseer.class, WipeClean.class, ZealousInquisitor.class,
        BrainFreeze.class, AvenMindcensor.class})
class AssembleTheTeamTest extends BaseCardTest {

    @Test
    @DisplayName("Searches only the top third of the library, rounded up")
    void searchesTopThirdOfLibrary() {
        Card firstCard = new AvenFarseer();
        Card secondCard = new WipeClean();
        Card thirdCard = new ZealousInquisitor();
        Card fourthCard = new BrainFreeze();
        harness.setLibrary(player1, List.of(firstCard, secondCard, thirdCard, fourthCard));

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getId)
                .containsExactly(firstCard.getId(), secondCard.getId());

        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(secondCard.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(firstCard.getId(), thirdCard.getId(), fourthCard.getId());
        harness.assertInGraveyard(player1, "Assemble the Team");
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("A library divisible by three offers exactly a third of its cards")
    void exactThirdIsNotRoundedFurther() {
        Card firstCard = new AvenFarseer();
        harness.setLibrary(player1, List.of(firstCard, new WipeClean(), new ZealousInquisitor()));

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(firstCard);
    }

    @Test
    @DisplayName("The only card of a one-card library can be found")
    void findsLastCardOfLibrary() {
        Card lastCard = new AvenFarseer();
        harness.setLibrary(player1, List.of(lastCard));

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(lastCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Searching an empty library finds nothing and finishes resolving")
    void emptyLibraryFindsNothing() {
        harness.setLibrary(player1, List.of());

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Assemble the Team");
    }

    @Test
    @DisplayName("The searching player must find a card, and it is not revealed")
    void mustFindCardWithoutRevealingIt() {
        Card firstCard = new AvenFarseer();
        harness.setLibrary(player1, List.of(firstCard, new WipeClean(), new ZealousInquisitor()));

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot fail to find");

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstCard);
        assertThat(gameLogContains("reveals")).isFalse();
    }

    @Test
    @CardUsed({AvenMindcensor.class})
    @DisplayName("An opponent's Aven Mindcensor limits a larger top third to the top four cards")
    void avenMindcensorLimitsLargerTopThird() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 13; i++) {
            library.add(new AvenFarseer());
        }
        harness.setLibrary(player1, library);

        harness.castFromHand(player1, new AssembleTheTeam(), "{B}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .extracting(Card::getId)
                .containsExactlyElementsOf(library.subList(0, 4).stream().map(Card::getId).toList());
    }
}
