package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GoblinRecruiter.class, GoblinHero.class, WindDrake.class,
        AvenMindcensor.class, ObNixilisUnshackled.class, PsychogenicProbe.class})
class GoblinRecruiterTest extends BaseCardTest {

    @Test
    @DisplayName("ETB prompts choice showing only Goblin cards from the library")
    void etbPromptsChoiceWithOnlyGoblins() {
        setupAndCast();
        Card goblinA = new GoblinHero();
        Card goblinB = new GoblinHero();
        harness.setLibrary(player1, List.of(goblinA, new WindDrake(), goblinB, new WindDrake()));

        resolveEtb();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactlyInAnyOrder(goblinA, goblinB);
    }

    @Test
    @DisplayName("Choosing a single Goblin puts it on top without a reorder step")
    void choosingSingleGoblinPutsOnTop() {
        setupAndCast();
        Card goblin = new GoblinHero();
        harness.setLibrary(player1, List.of(goblin, new WindDrake(), new WindDrake()));

        resolveEtb();
        find(player1, goblin);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(goblin.getId());
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Choosing multiple Goblins triggers a reorder step, then places them on top")
    void choosingMultipleGoblinsReordersOnTop() {
        setupAndCast();
        Card goblinA = new GoblinHero();
        Card goblinB = new GoblinHero();
        harness.setLibrary(player1, List.of(goblinA, goblinB, new WindDrake()));

        resolveEtb();
        find(player1, goblinA, goblinB);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);

        // Put goblinB on top, goblinA second (order [1, 0])
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(3);
        assertThat(library.get(0).getId()).isEqualTo(goblinB.getId());
        assertThat(library.get(1).getId()).isEqualTo(goblinA.getId());
    }

    @Test
    @DisplayName("Choosing some Goblins reveals the choice and leaves the others in the library")
    void choosingSubsetRevealsAndLeavesUnchosenGoblinsInLibrary() {
        setupAndCast();
        Card chosenGoblin = new GoblinHero();
        Card unchosenGoblin = new GoblinHero();
        Card nonGoblin = new WindDrake();
        harness.setLibrary(player1, List.of(chosenGoblin, unchosenGoblin, nonGoblin));

        resolveEtb();
        find(player1, chosenGoblin);

        assertThat(gd.interaction.activeInteraction()).isNull();
        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(3);
        assertThat(library.getFirst().getId()).isEqualTo(chosenGoblin.getId());
        assertThat(library).contains(unchosenGoblin, nonGoblin);
        assertThat(gameLogContains("reveals " + chosenGoblin.getName())).isTrue();
    }

    @Test
    @DisplayName("Choosing zero Goblins leaves all cards in the library")
    void choosingZeroKeepsLibrary() {
        setupAndCast();
        Card goblin = new GoblinHero();
        harness.setLibrary(player1, List.of(goblin, new WindDrake()));

        resolveEtb();
        find(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId()))
                .hasSize(2)
                .anyMatch(c -> c.getId().equals(goblin.getId()));
    }

    @Test
    @DisplayName("No Goblins in library: no prompt, library is shuffled")
    void noGoblinsShufflesLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new WindDrake(), new WindDrake()));

        resolveEtb();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("finds no Goblin cards"));
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("An opponent's top-four replacement limits the Goblin search")
    void opponentSearchIsLimitedToTopFourCards() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card hiddenGoblin = new GoblinHero();
        harness.setLibrary(player1, List.of(
                new WindDrake(), new WindDrake(), new WindDrake(), new WindDrake(), hiddenGoblin));

        setupAndCast();
        resolveEtb();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).contains(hiddenGoblin);
    }

    @Test
    @CardUsed(ObNixilisUnshackled.class)
    @DisplayName("Searching triggers an opponent's library-search ability")
    void searchTriggersOpponentSearchAbility() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.addToBattlefield(player1, new WindDrake());
        harness.setLife(player1, 20);
        harness.setLibrary(player1, List.of(new GoblinHero(), new WindDrake()));

        setupAndCast();
        resolveEtb();
        find(player1);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();

        Permanent recruiter = findPermanent(player1, "Goblin Recruiter");
        harness.handlePermanentChosen(player1, recruiter.getId());

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("An empty library still shuffles and triggers Psychogenic Probe")
    void emptyLibraryStillTriggersShuffleAbility() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        harness.setLibrary(player1, List.of());

        setupAndCast();
        resolveEtb();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Choosing the entire library still triggers a shuffle before ordering the Goblins")
    void choosingEntireLibraryStillTriggersShuffle() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLife(player1, 20);
        Card goblinA = new GoblinHero();
        Card goblinB = new GoblinRecruiter();
        harness.setLibrary(player1, List.of(goblinA, goblinB));

        setupAndCast();
        resolveEtb();
        find(player1, goblinA, goblinB);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(goblinB, goblinA);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("A top-four search can find visible Goblins but not Goblins below the fourth card")
    void restrictedSearchFindsOnlyVisibleGoblins() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card visibleGoblin = new GoblinHero();
        Card hiddenGoblin = new GoblinRecruiter();
        Card drakeA = new WindDrake();
        Card drakeB = new WindDrake();
        Card drakeC = new WindDrake();
        harness.setLibrary(player1, List.of(drakeA, drakeB, drakeC, visibleGoblin, hiddenGoblin));

        setupAndCast();
        resolveEtb();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(visibleGoblin);
        find(player1, visibleGoblin);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(visibleGoblin);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(drakeA, drakeB, drakeC, visibleGoblin, hiddenGoblin);
        assertThat(gameLogContains("reveals " + visibleGoblin.getName())).isTrue();
    }

    private void setupAndCast() {
        harness.castFromHand(player1, new GoblinRecruiter(), "{1}{R}");
    }

    private void resolveEtb() {
        resolveAllTriggers();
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
