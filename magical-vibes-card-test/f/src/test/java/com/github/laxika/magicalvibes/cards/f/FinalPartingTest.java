package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.b.BalothGorger;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FinalParting.class, Plains.class, Swamp.class, BalothGorger.class})
class FinalPartingTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Final Parting puts it on the stack as a sorcery")
    void castingPutsOnStack() {
        harness.setHand(player1, List.of(new FinalParting()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, 0);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Resolving Final Parting presents all cards from library for first pick (hand)")
    void resolvingPresentsAllCardsForHandPick() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(4);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().prompt())
                .contains("into your hand");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().laterParts()).hasSize(1);
    }

    @Test
    @DisplayName("Both cards are found before the first goes to the hand; the second pick doesn't offer the first card")
    void firstPickToHandThenGraveyardSearch() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int handBefore = gd.playerHands.get(player1.getId()).size();

        // Pick first card for hand
        String chosenName = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().getFirst().getName();
        harness.handleCardChosen(player1, 0);

        // The same search goes on for the card to put into the graveyard
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().prompt())
                .contains("into your graveyard");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().laterParts()).isEmpty();
        // The card already found isn't offered again
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(3);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getName().equals(chosenName));
    }

    @Test
    @DisplayName("Second pick puts card into graveyard and shuffles library")
    void secondPickToGraveyard() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();

        // First pick: hand
        harness.handleCardChosen(player1, 0);
        // Second pick: graveyard
        String graveyardCardName = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().getFirst().getName();
        harness.handleCardChosen(player1, 0);

        // Card is in graveyard (Final Parting itself + the chosen card)
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getName().equals(graveyardCardName));

        // Interaction cleared
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Both picks choose different cards correctly")
    void bothPicksChooseDifferentCards() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int handBefore = gd.playerHands.get(player1.getId()).size();

        // First search: pick Plains for hand
        int plainsIndex = findCardIndex(gd, "Plains");
        harness.handleCardChosen(player1, plainsIndex);

        // Second search: pick Baloth Gorger for graveyard
        int gorgerIndex = findCardIndex(gd, "Baloth Gorger");
        harness.handleCardChosen(player1, gorgerIndex);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        harness.assertInHand(player1, "Plains");
        harness.assertInGraveyard(player1, "Baloth Gorger");
    }

    @Test
    @DisplayName("First pick is unrestricted (canFailToFind is false)")
    void firstPickCannotFailToFind() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isFalse();
    }

    @Test
    @DisplayName("Second pick is unrestricted (canFailToFind is false)")
    void secondPickCannotFailToFind() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isFalse();
    }

    @Test
    @DisplayName("Library with only one card: hand pick offered, no graveyard pick")
    void libraryWithOneCard() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new Plains()));

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(1);

        // Pick the only card for hand
        harness.handleCardChosen(player1, 0);

        // Library is now empty — no second pick, just finishes
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Plains");
    }

    @Test
    @DisplayName("Empty library logs and does not crash")
    void emptyLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("it is empty"));
    }

    @Test
    @DisplayName("Final Parting goes to graveyard after fully resolving")
    void goesToGraveyardAfterResolving() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        // First pick: hand
        harness.handleCardChosen(player1, 0);
        // Second pick: graveyard
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Final Parting");
    }

    @Test
    @DisplayName("The card put into the hand is named to nobody, neither as it is found nor as it moves")
    void handCardIsNotNamed() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();
        String handCard = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().getFirst().getName();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gameLogContains(handCard)).isFalse();
        harness.assertInHand(player1, handCard);
    }

    @Test
    @DisplayName("First pick does not reveal (unrestricted search)")
    void firstPickDoesNotReveal() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().reveals()).isFalse();
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("An empty library still shuffles and triggers Psychogenic Probe")
    void emptyLibraryStillTriggersShuffleAbility() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Final Parting");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Finding the only card still shuffles the now-empty library once")
    void oneCardLibraryTriggersShuffleAbility() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        setupAndCast();
        harness.setLibrary(player1, List.of(new Plains()));

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Plains");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Final Parting shuffles exactly once, after both cards have been chosen")
    void shufflesOnceAfterBothPicks() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, findCardIndex(gd, "Plains"));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().reveals())
                .isFalse();
        harness.handleCardChosen(player1, findCardIndex(gd, "Baloth Gorger"));

        harness.assertInHand(player1, "Plains");
        harness.assertInGraveyard(player1, "Baloth Gorger");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    private void setupAndCast() {
        harness.setHand(player1, List.of(new FinalParting()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castSorcery(player1, 0, 0);
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new Plains(), new Swamp(), new BalothGorger(), new BalothGorger()));
    }

    private int findCardIndex(GameData gd, String cardName) {
        var cards = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getName().equals(cardName)) {
                return i;
            }
        }
        throw new IllegalStateException("Card not found: " + cardName);
    }
}
