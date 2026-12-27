package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BoldwyrHeavyweights.class, Forest.class, GrizzlyBears.class, Plains.class})
class BoldwyrHeavyweightsTest extends BaseCardTest {

    @Test
    @DisplayName("ETB prompts the opponent to search for a creature card to battlefield")
    void etbPromptsOpponentCreatureSearch() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();
        harness.handleMayAbilityChosen(player2, true);

        GameData gd = harness.getGameData();
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        // The opponent, not the controller, searches.
        assertThat(search.params().playerId()).isEqualTo(player2.getId());
        // Only creature cards are offered, and the chosen one goes onto the opponent's battlefield.
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Grizzly Bears");
        harness.handleCardChosen(player2, 0);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Opponent picks a creature and it enters their battlefield untapped")
    void opponentCreatureEntersUntapped() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();
        harness.handleMayAbilityChosen(player2, true);

        GameData gd = harness.getGameData();
        int before = gd.playerBattlefields.get(player2.getId()).size();
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        int bearsIndex = indexOfCreature(search);

        harness.handleCardChosen(player2, bearsIndex);

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(before + 1);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard().hasType(CardType.CREATURE) && !p.isTapped());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Opponent may decline without searching their library")
    void opponentCanDecline() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();

        GameData gd = harness.getGameData();
        int before = gd.playerBattlefields.get(player2.getId()).size();

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(before);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
    }

    @Test
    @DisplayName("A library with no creatures still offers an optional search")
    void noCreaturesStillOffersOptionalSearch() {
        castHeavyweights();
        harness.setLibrary(player2, List.of(new Plains(), new Forest()));
        resolveEtb();

        GameData gd = harness.getGameData();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Offering a search does not count as searching before the opponent chooses")
    void offeringSearchDoesNotCountAsSearching() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
    }

    @Test
    @DisplayName("An empty library does not automatically count as an accepted search")
    void emptyLibraryDoesNotAutomaticallySearch() {
        castHeavyweights();
        harness.setLibrary(player2, List.of());
        resolveEtb();

        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("A selected creature leaves the library and only the opponent searches")
    void selectedCreatureLeavesLibrary() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();
        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player2, indexOfCreature(search));

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Plains", "Forest");
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isTrue();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
    }

    @Test
    @DisplayName("The trigger leaves the stack once the opponent has searched")
    void triggerLeavesStackAfterSearch() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, indexOfCreature(
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The trigger leaves the stack once the opponent declines to search")
    void triggerLeavesStackAfterDecline() {
        castHeavyweights();
        setupOpponentLibrary(player2);
        resolveEtb();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("In a three-player game every opponent decides and searches, and what they find enters together")
    void everyOpponentSearches() {
        Player player3 = harness.addOpponent("Charlie");
        castHeavyweights();
        setupOpponentLibrary(player2);
        setupOpponentLibrary(player3);
        resolveEtb();

        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player3, true);
        for (Player searcher : List.of(player2, player3)) {
            PendingInteraction.LibrarySearch search =
                    gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search.params().playerId()).isEqualTo(searcher.getId());
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            harness.handleCardChosen(searcher, indexOfCreature(search));
        }

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player3, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("In a three-player game an opponent who declines doesn't keep the next one from searching")
    void decliningOpponentDoesNotStopTheNext() {
        Player player3 = harness.addOpponent("Charlie");
        castHeavyweights();
        setupOpponentLibrary(player2);
        setupOpponentLibrary(player3);
        resolveEtb();

        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player3, true);
        harness.handleCardChosen(player3, indexOfCreature(
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)));

        harness.assertOnBattlefield(player3, "Grizzly Bears");
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private void castHeavyweights() {
        harness.setHand(player1, List.of(new BoldwyrHeavyweights()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castCreature(player1, 0);
    }

    private void resolveEtb() {
        harness.passBothPriorities(); // resolve creature spell, ETB trigger goes on stack
        harness.passBothPriorities(); // resolve ETB trigger
    }

    private int indexOfCreature(PendingInteraction.LibrarySearch search) {
        List<Card> cards = search.params().cards();
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).hasType(CardType.CREATURE)) {
                return i;
            }
        }
        throw new IllegalStateException("No creature in search options");
    }

    private void setupOpponentLibrary(Player player) {
        harness.setLibrary(player, List.of(new Plains(), new GrizzlyBears(), new Forest()));
    }
}
