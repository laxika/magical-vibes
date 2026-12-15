package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.n.Negate;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FiremindsForesight.class, Cancel.class, Negate.class, Shock.class, EliteVanguard.class,
        ObNixilisUnshackled.class, AvenMindcensor.class})
class FiremindsForesightTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving first offers only mana-value-3 instants, revealed, to hand")
    void firstPickIsManaValue3InstantToHand() {
        setupAndCast();
        setupFullLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Cancel");
        assertThat(search.params().destination()).isEqualTo(LibrarySearchDestination.HAND);
        assertThat(search.params().reveals()).isTrue();
        assertThat(search.params().canFailToFind()).isTrue();
        assertThat(search.params().followUp().remainingToHandPicks())
                .extracting(LibrarySearchFollowUp.ToHandPick::label)
                .containsExactly("instant card with mana value 2", "instant card with mana value 1");
    }

    @Test
    @DisplayName("Picking each mana value puts those instants into hand and shuffles once")
    void picksInstantsWithManaValues3Then2Then1() {
        setupAndCast();
        setupFullLibrary();

        harness.passBothPriorities();
        GameData gd = harness.getGameData();

        for (int i = 0; i < 3; i++) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .contains("Cancel", "Negate", "Shock");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(e -> e.contains("shuffled"));
    }

    @Test
    @DisplayName("Second pick offers only mana-value-2 instants after the mana-value-3 pick")
    void secondPickIsManaValue2() {
        setupAndCast();
        setupFullLibrary();

        harness.passBothPriorities();
        GameData gd = harness.getGameData();

        harness.handleCardChosen(player1, 0);

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Negate");
        assertThat(search.params().followUp().remainingToHandPicks())
                .extracting(LibrarySearchFollowUp.ToHandPick::label)
                .containsExactly("instant card with mana value 1");
    }

    @Test
    @DisplayName("A mana value absent from the library is skipped without a pick")
    void absentManaValueIsSkipped() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new Cancel(), new Shock(), new EliteVanguard()));

        harness.passBothPriorities();
        GameData gd = harness.getGameData();

        harness.handleCardChosen(player1, 0);

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Shock");
    }

    @Test
    @DisplayName("Failing to find a mana value takes no card and continues to the next")
    void mayFailToFindManaValue() {
        setupAndCast();
        setupFullLibrary();

        harness.passBothPriorities();
        GameData gd = harness.getGameData();

        harness.handleCardChosen(player1, -1);
        for (int i = 0; i < 2; i++) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .doesNotContain("Cancel")
                .contains("Negate", "Shock");
    }

    @Test
    @DisplayName("Empty library resolves without a search interaction")
    void emptyLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(e -> e.contains("shuffled"));
    }

    @Test
    @DisplayName("Declining all three searches leaves every card in the library and shuffles once")
    void mayDeclineEverySearch() {
        setupAndCast();
        setupFullLibrary();
        harness.passBothPriorities();

        for (int i = 0; i < 3; i++) {
            harness.handleCardChosen(player1, -1);
        }

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Cancel", "Negate", "Shock", "Elite Vanguard");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(e -> e.contains("shuffled"))).hasSize(1);
    }

    @Test
    @DisplayName("A library with no eligible instants still shuffles without offering a creature")
    void noEligibleInstants() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new EliteVanguard()));
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Elite Vanguard");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(e -> e.contains("shuffled"))).hasSize(1);
    }

    @Test
    @DisplayName("Each chosen instant is revealed and moved immediately, before the final shuffle")
    void cardsAreRevealedAndMovedBeforeNextSearch() {
        setupAndCast();
        setupFullLibrary();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Cancel");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .doesNotContain("Cancel");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(e -> e.contains("reveals Cancel"))
                .noneMatch(e -> e.contains("shuffled"));

        harness.handleCardChosen(player1, 0);
        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Shock");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Cancel", "Negate");

        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Elite Vanguard");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(e -> e.contains("reveals Negate"))
                .anyMatch(e -> e.contains("reveals Shock"));
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(e -> e.contains("shuffled"))).hasSize(1);
    }

    @Test
    @DisplayName("Searching an empty library still counts as a search")
    void emptyLibrarySearchIsRecorded() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        assertThat(LibraryHistory.searched(harness.getGameData().turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Searching with no instant of those mana values still counts as a search")
    void searchFindingNothingIsRecorded() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new EliteVanguard()));

        harness.passBothPriorities();

        assertThat(LibraryHistory.searched(harness.getGameData().turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Finding three instants is one search, so an opponent's Ob Nixilis triggers once")
    void threePicksAreOneSearch() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        setupAndCast();
        setupFullLibrary();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player1, 10);
    }

    @Test
    @DisplayName("An opponent's Aven Mindcensor limits every pick to the top four cards of the library")
    void mindcensorLimitsEveryPickToTheTopFourCards() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        setupAndCast();
        Cancel withinLimit = new Cancel();
        Negate outsideLimit = new Negate();
        harness.setLibrary(player1, List.of(new EliteVanguard(), new EliteVanguard(), withinLimit,
                new EliteVanguard(), outsideLimit, new Shock()));

        harness.passBothPriorities();
        GameData gd = harness.getGameData();
        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(withinLimit);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(withinLimit);
        assertThat(gd.playerDecks.get(player1.getId())).contains(outsideLimit)
                .extracting(Card::getName).contains("Shock");
    }

    private void setupAndCast() {
        harness.setHand(player1, List.of(new FiremindsForesight()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0);
    }

    private void setupFullLibrary() {
        harness.setLibrary(player1, List.of(new Cancel(), new Negate(), new Shock(), new EliteVanguard()));
    }
}
