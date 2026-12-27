package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AvenFlock;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DwarvenRecruiter.class, DwarvenGrunt.class, AvenFlock.class})
class DwarvenRecruiterTest extends BaseCardTest {

    @Test
    @DisplayName("ETB prompts choice showing only Dwarf cards from the library")
    void etbPromptsChoiceWithOnlyDwarves() {
        setupAndCast();
        Card dwarfA = new DwarvenGrunt();
        Card dwarfB = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarfA, new AvenFlock(), dwarfB, new AvenFlock()));

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactlyInAnyOrder(dwarfA, dwarfB);
    }

    @Test
    @DisplayName("Choosing a single Dwarf puts it on top without a reorder step")
    void choosingSingleDwarfPutsOnTop() {
        setupAndCast();
        Card dwarf = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarf, new AvenFlock(), new AvenFlock()));

        resolveAllTriggers();
        find(player1, dwarf);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(dwarf.getId());
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Choosing multiple Dwarves triggers a reorder step, then places them on top")
    void choosingMultipleDwarvesReordersOnTop() {
        setupAndCast();
        Card dwarfA = new DwarvenGrunt();
        Card dwarfB = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarfA, dwarfB, new AvenFlock()));

        resolveAllTriggers();
        find(player1, dwarfA, dwarfB);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(3);
        assertThat(library.get(0).getId()).isEqualTo(dwarfB.getId());
        assertThat(library.get(1).getId()).isEqualTo(dwarfA.getId());
    }

    @Test
    @DisplayName("Choosing a subset reveals the chosen Dwarf and returns the others to the library")
    void choosingSubsetRevealsChosenAndReturnsOthers() {
        setupAndCast();
        Card chosenDwarf = new DwarvenGrunt();
        Card unchosenDwarf = new DwarvenGrunt();
        Card nonDwarf = new AvenFlock();
        harness.setLibrary(player1, List.of(chosenDwarf, unchosenDwarf, nonDwarf));

        resolveAllTriggers();
        find(player1, chosenDwarf);

        assertThat(gd.interaction.activeInteraction()).isNull();
        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(3);
        assertThat(library.getFirst()).isSameAs(chosenDwarf);
        assertThat(library).contains(unchosenDwarf, nonDwarf);
        assertThat(gameLogContains("reveals " + chosenDwarf.getName())).isTrue();
    }

    @Test
    @DisplayName("Choosing zero Dwarves leaves all cards in the library")
    void choosingZeroKeepsLibrary() {
        setupAndCast();
        Card dwarf = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarf, new AvenFlock()));

        resolveAllTriggers();
        find(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId()))
                .hasSize(2)
                .anyMatch(c -> c.getId().equals(dwarf.getId()));
    }

    @Test
    @DisplayName("No Dwarves in library: no prompt, library is shuffled")
    void noDwarvesInLibraryShufflesLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new AvenFlock(), new AvenFlock()));

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("finds no Dwarf cards"));
    }

    @Test
    @DisplayName("An empty library search does not prompt")
    void emptyLibraryDoesNotPrompt() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gameLogContains("library but it is empty")).isTrue();
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Searching an empty library still triggers shuffle abilities")
    void emptyLibraryStillTriggersShuffleAbilities() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        setupAndCast();
        harness.setLibrary(player1, List.of());

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Choosing zero Dwarves still triggers shuffle abilities")
    void choosingZeroStillTriggersShuffleAbilities() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        setupAndCast();
        Card dwarf = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarf));

        resolveAllTriggers();
        find(player1);
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(dwarf);
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Selecting the entire library still shuffles before placing the Dwarf on top")
    void selectingEntireLibraryStillTriggersShuffleAbilities() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        setupAndCast();
        Card dwarf = new DwarvenGrunt();
        harness.setLibrary(player1, List.of(dwarf));

        resolveAllTriggers();
        find(player1, dwarf);
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(dwarf);
    }

    @Test
    @DisplayName("The search uses only the controller's library")
    void doesNotSearchOpponentsLibrary() {
        setupAndCast();
        Card ownDwarf = new DwarvenGrunt();
        Card opposingDwarf = new DwarvenGrunt();
        Card opposingNonDwarf = new AvenFlock();
        harness.setLibrary(player1, List.of(ownDwarf));
        harness.setLibrary(player2, List.of(opposingNonDwarf, opposingDwarf));

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(ownDwarf);
        find(player1, ownDwarf);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownDwarf);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingNonDwarf, opposingDwarf);
    }

    private void setupAndCast() {
        harness.castFromHand(player1, new DwarvenRecruiter(), "{2}{R}");
    }

    /** {@code searcher} finds these cards one after another and then stops searching if more could be found. */
    private void find(Player searcher, Card... found) {
        for (Card card : found) {
            harness.handleCardChosen(searcher, offered().indexOf(card));
        }
        if (gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class) != null) {
            harness.handleCardChosen(searcher, -1);
        }
    }

    private List<Card> offered() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
    }
}
