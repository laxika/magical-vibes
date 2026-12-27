package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.d.DuskImp;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Entomb.class, DuskImp.class, Plains.class, Swamp.class})
class EntombTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving offers any library card for the graveyard")
    void offersAnyCardForGraveyard() {
        castEntomb();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName)
                .containsExactly("Dusk Imp", "Plains", "Swamp");
        assertThat(search.params().reveals()).isFalse();
        assertThat(search.params().canFailToFind()).isFalse();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(takeFirstOffered(player1));
    }

    @Test
    @DisplayName("Choosing a card puts it into the graveyard and shuffles the library")
    void choosingCardPutsItIntoGraveyard() {
        castEntomb();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int librarySizeBefore = gd.playerDecks.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .contains("Dusk Imp", "Entomb");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySizeBefore - 1);
        assertThat(gd.playerDecks.get(player1.getId()))
                .noneMatch(card -> card.getName().equals("Dusk Imp"));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("An empty library completes the search without prompting")
    void emptyLibraryCompletesSearch() {
        castEntomb();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Entomb");
        assertThat(gameLogContains("it is empty")).isTrue();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("An unrestricted search cannot fail to find a card")
    void cannotFailToFind() {
        castEntomb();
        setupLibrary();

        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot fail to find");
    }

    @Test
    @DisplayName("A land can be selected and only the controller's library is searched")
    void choosingLandLeavesOpponentsLibraryUntouched() {
        castEntomb();
        Plains chosenLand = new Plains();
        Swamp remainingCard = new Swamp();
        DuskImp opponentsCard = new DuskImp();
        harness.setLibrary(player1, List.of(chosenLand, remainingCard));
        harness.setLibrary(player2, List.of(opponentsCard));

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chosenLand);
        harness.assertInGraveyard(player1, "Entomb");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remainingCard);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsCard);
        harness.assertNotInGraveyard(player2, "Dusk Imp");
        harness.assertNotInHand(player1, "Plains");
        harness.assertNotOnBattlefield(player1, "Plains");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    private void castEntomb() {
        harness.castFromHand(player1, new Entomb(), "{B}");
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new DuskImp(), new Plains(), new Swamp()));
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Under Opposition Agent the card found is exiled for the Agent's player and never reaches the graveyard")
    void oppositionAgentExilesTheFoundCard() {
        harness.addToBattlefield(player2, new OppositionAgent());
        castEntomb();
        setupLibrary();
        harness.passBothPriorities();

        harness.handleCardChosen(player2, 0);

        harness.assertNotInGraveyard(player1, "Dusk Imp");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName).containsExactly("Dusk Imp");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(RestInPeace.class)
    @DisplayName("With Rest in Peace the card found is exiled instead of put into the graveyard")
    void restInPeaceExilesTheFoundCard() {
        harness.addToBattlefield(player2, new RestInPeace());
        castEntomb();
        setupLibrary();
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        harness.assertNotInGraveyard(player1, "Dusk Imp");
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getName).contains("Dusk Imp");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }
}
