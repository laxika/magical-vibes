package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BorderlandExplorer.class, Forest.class, GrizzlyBears.class, Plains.class,
        AvenMindcensor.class})
class BorderlandExplorerTest extends BaseCardTest {

    @Test
    @DisplayName("Each player who discarded may search for a basic land card and put it into their hand")
    void playersWhoDiscardMaySearchForBasicLandsToHand() {
        BorderlandExplorer explorer = new BorderlandExplorer();
        GrizzlyBears controllerDiscard = new GrizzlyBears();
        GrizzlyBears opponentDiscard = new GrizzlyBears();
        Forest forest = new Forest();
        Plains plains = new Plains();
        harness.setHand(player1, List.of(explorer, controllerDiscard));
        harness.setHand(player2, List.of(opponentDiscard));
        harness.setLibrary(player1, List.of(forest));
        harness.setLibrary(player2, List.of(plains));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseDiscard(player1, 0);
        chooseDiscard(player2, 0);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().playerId()).isEqualTo(player1.getId());
        assertThat(search.params().cards()).containsExactly(forest);

        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player2, true);

        search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().playerId()).isEqualTo(player2.getId());
        assertThat(search.params().cards()).containsExactly(plains);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(controllerDiscard);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opponentDiscard);
    }

    @Test
    @DisplayName("Only players who discarded may search, and a searcher may find nothing")
    void onlyPlayersWhoDiscardedReceiveTheSearchAndTheyMayFailToFind() {
        BorderlandExplorer explorer = new BorderlandExplorer();
        GrizzlyBears controllerDiscard = new GrizzlyBears();
        GrizzlyBears opponentDiscard = new GrizzlyBears();
        Forest forest = new Forest();
        Plains plains = new Plains();
        harness.setHand(player1, List.of(explorer, controllerDiscard));
        harness.setHand(player2, List.of(opponentDiscard));
        harness.setLibrary(player1, List.of(forest));
        harness.setLibrary(player2, List.of(plains));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseDiscard(player1, 0);
        chooseNoDiscard(player2);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().playerId()).isEqualTo(player1.getId());
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(controllerDiscard);
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(opponentDiscard);
    }

    @Test
    @DisplayName("Nothing is discarded until every player has chosen, then the chosen cards are discarded together")
    void discardChoicesStayHiddenUntilEveryPlayerHasChosen() {
        BorderlandExplorer explorer = new BorderlandExplorer();
        GrizzlyBears controllerDiscard = new GrizzlyBears();
        GrizzlyBears opponentDiscard = new GrizzlyBears();
        harness.setHand(player1, List.of(explorer, controllerDiscard));
        harness.setHand(player2, List.of(opponentDiscard));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Plains()));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseDiscard(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(controllerDiscard);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(controllerDiscard);

        chooseDiscard(player2, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(controllerDiscard);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opponentDiscard);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    @Test
    @DisplayName("A player who may search is asked although the searchable cards hold no basic land, and may decline")
    void maySearchIsOfferedWithNothingToFind() {
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(new BorderlandExplorer(), discarded));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new AvenMindcensor());
        List<Card> library = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new Forest());
        harness.setLibrary(player1, library);
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseDiscard(player1, 0);

        PendingInteraction.MaySearchLibraryChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MaySearchLibraryChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.search().cards()).isEmpty();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("finds no"));
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library);
    }

    @Test
    @DisplayName("The cards found are set aside and revealed together after the last search")
    void findsAreRevealedTogether() {
        Forest forest = new Forest();
        Plains plains = new Plains();
        harness.setHand(player1, List.of(new BorderlandExplorer(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(forest));
        harness.setLibrary(player2, List.of(plains));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseDiscard(player1, 0);
        chooseDiscard(player2, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.clearMessages();
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId())
                .isEqualTo(player2.getId());
        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("Forest"));
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(harness.getConn2().getSentMessages()).noneMatch(message -> message.contains("Forest"));

        harness.handleCardChosen(player2, 0);

        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("reveals Forest"));
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("reveals Plains"));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(plains);
    }

    private void chooseDiscard(com.github.laxika.magicalvibes.model.Player player, int handIndex) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleMultipleCardsChosen(player,
                List.of(gd.playerHands.get(player.getId()).get(handIndex).getId()));
    }

    private void chooseNoDiscard(com.github.laxika.magicalvibes.model.Player player) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleMultipleCardsChosen(player, List.of());
    }
}
