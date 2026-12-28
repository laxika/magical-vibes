package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshioksForerunner.class, AshiokSculptorOfFears.class, LeoninArbiter.class})
class AshioksForerunnerTest extends BaseCardTest {

    @Test
    @DisplayName("Accepts optional search from graveyard")
    void acceptsOptionalSearchFromGraveyard() {
        Card ashiok = new AshiokSculptorOfFears();
        harness.setGraveyard(player1, List.of(ashiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardFound(player1, ashiok);

        harness.assertInHand(player1, "Ashiok, Sculptor of Fears");
        harness.assertNotInGraveyard(player1, "Ashiok, Sculptor of Fears");
    }

    @Test
    @DisplayName("Accepts optional search from library")
    void acceptsOptionalSearchFromLibrary() {
        Card ashiok = new AshiokSculptorOfFears();
        harness.setLibrary(player1, List.of(ashiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardFound(player1, ashiok);

        harness.assertInHand(player1, "Ashiok, Sculptor of Fears");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Taking Ashiok from the graveyard without searching the library leaves the library unsearched")
    void graveyardOnlySearchDoesNotSearchLibrary() {
        Card graveyardAshiok = new AshiokSculptorOfFears();
        Card libraryAshiok = new AshiokSculptorOfFears();
        harness.setGraveyard(player1, List.of(graveyardAshiok));
        harness.setLibrary(player1, List.of(libraryAshiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);


        assertThat(gd.playerHands.get(player1.getId())).containsExactly(graveyardAshiok);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryAshiok);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
    }

    @Test
    @DisplayName("Searching only the graveyard can't leave Ashiok unfound there")
    void graveyardOnlySearchMustFindAshiok() {
        Card ashiok = new AshiokSculptorOfFears();
        Card otherAshiok = new AshiokSculptorOfFears();
        harness.setGraveyard(player1, List.of(ashiok, otherAshiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);

        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class);
        harness.handleCardFound(player1, otherAshiok);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(otherAshiok);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ashiok);
    }

    @Test
    @DisplayName("A library search may leave Ashiok unfound")
    void librarySearchMayFailToFind() {
        Card ashiok = new AshiokSculptorOfFears();
        harness.setLibrary(player1, List.of(ashiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ashiok);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Finds only the controller's cards with the exact name Ashiok, Sculptor of Fears")
    void ignoresOtherNamesAndOpponentsCards() {
        Card otherCard = new AshioksForerunner();
        Card ashiok = new AshiokSculptorOfFears();
        Card opponentsAshiok = new AshiokSculptorOfFears();
        harness.setLibrary(player1, List.of(otherCard, ashiok));
        harness.setGraveyard(player1, List.of(new AshioksForerunner()));
        harness.setGraveyard(player2, List.of(opponentsAshiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(ashiok);
        harness.handleCardFound(player1, ashiok);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ashiok);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(otherCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentsAshiok);
    }

    @Test
    @DisplayName("While the library can't be searched the graveyard still may be")
    void unsearchableLibraryLeavesTheGraveyard() {
        Card ashiok = new AshiokSculptorOfFears();
        Card libraryAshiok = new AshiokSculptorOfFears();
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.setGraveyard(player1, List.of(ashiok));
        harness.setLibrary(player1, List.of(libraryAshiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ashiok);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryAshiok);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
    }

    @Test
    @DisplayName("The search can be declined")
    void maySearchCanBeDeclined() {
        Card ashiok = new AshiokSculptorOfFears();
        harness.setGraveyard(player1, List.of(ashiok));
        castForerunner();

        resolveEnterTheBattlefieldTrigger();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Ashiok, Sculptor of Fears");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void castForerunner() {
        harness.castFromHand(player1, new AshioksForerunner(), "{3}{U}{B}");
    }

    private void resolveEnterTheBattlefieldTrigger() {
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
