package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.c.CityOfBrass;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CityOfBrass.class, Forest.class, Island.class, Mountain.class, Plains.class, UntamedWilds.class})
class UntamedWildsTest extends BaseCardTest {

    @Test
    @DisplayName("Presents basic lands with destination battlefield (untapped)")
    void resolvingPresentsBasicLandsToBattlefield() {
        castAndOpenLibrarySearch();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(4)
                .allMatch(c -> c instanceof Plains
                        || c instanceof Forest
                        || c instanceof Island
                        || c instanceof Mountain)
                .noneMatch(CityOfBrass.class::isInstance);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().destination())
                .isEqualTo(LibrarySearchDestination.BATTLEFIELD);
    }

    @Test
    @DisplayName("Chosen basic land enters the battlefield untapped")
    void chosenBasicLandEntersUntapped() {
        castAndOpenLibrarySearch();

        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore + 1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() instanceof Plains && !p.isTapped());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Player can fail to find")
    void canFailToFind() {
        castAndOpenLibrarySearch();

        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Failing to find leaves the library unchanged and shuffles")
    void failingToFindLeavesLibraryUnchangedAndShuffles() {
        setupAndCast();
        setupLibrary();
        List<Card> libraryBefore = List.copyOf(gd.playerDecks.get(player1.getId()));

        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(libraryBefore);
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Resolving with no basic lands in library does not prompt")
    void noBasicLandsNoPrompt() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new UntamedWilds(), new UntamedWilds()));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Searches only the controller's library")
    void onlySearchesControllersLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new UntamedWilds()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).anyMatch(Forest.class::isInstance);
    }

    private void setupAndCast() {
        harness.castFromHand(player1, new UntamedWilds(), "{2}{G}");
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(
                new Plains(), new Forest(), new Island(), new Mountain(), new CityOfBrass()));
    }

    @Test
    @DisplayName("Chosen basic land is removed from the library and the library is shuffled")
    void chosenBasicLandIsRemovedAndLibraryIsShuffled() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        Card chosenCard = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().getFirst();
        int libraryBefore = gd.playerDecks.get(player1.getId()).size();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId()))
                .hasSize(libraryBefore - 1)
                .noneMatch(card -> card.getId().equals(chosenCard.getId()));
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Resolving with an empty library does not prompt and still shuffles")
    void emptyLibraryNoPrompt() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gameLogContains("it is empty")).isTrue();
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Chosen basic land leaves the library and the library is shuffled")
    void chosenBasicLandLeavesLibraryAndShuffles() {
        castAndOpenLibrarySearch();

        Card chosenCard = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().getFirst();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(chosenCard);
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Selecting a later basic land puts only that card onto the controller's battlefield")
    void selectingLaterBasicLandPutsOnlyChosenCardOntoBattlefield() {
        setupAndCast();
        Plains unchosen = new Plains();
        Mountain chosen = new Mountain();
        CityOfBrass nonbasic = new CityOfBrass();
        harness.setLibrary(player1, List.of(nonbasic, unchosen, chosen));
        int controllerBattlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        int opponentBattlefieldBefore = gd.playerBattlefields.get(player2.getId()).size();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(controllerBattlefieldBefore + 1)
                .anyMatch(permanent -> permanent.getCard().getId().equals(chosen.getId())
                        && !permanent.isTapped());
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(opponentBattlefieldBefore);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(nonbasic, unchosen);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(chosen);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Untamed Wilds");
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    private void castAndOpenLibrarySearch() {
        setupAndCast();
        setupLibrary();
        harness.passBothPriorities();
    }
}
