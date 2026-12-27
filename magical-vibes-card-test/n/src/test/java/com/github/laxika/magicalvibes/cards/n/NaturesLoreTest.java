package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GoldenBear;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Forest.class, GoldenBear.class, Island.class, NaturesLore.class, Plains.class, TropicalIsland.class})
class NaturesLoreTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving presents only Forest cards, destined for the battlefield")
    void presentsForestSearchToBattlefield() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().reveals())
                .isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind())
                .isTrue();

        Card found = takeFirstOffered(player1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == found && !permanent.isTapped());
    }

    @Test
    @DisplayName("Chosen Forest enters the battlefield untapped")
    void chosenForestEntersBattlefieldUntapped() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore + 1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(findPermanent(player1, "Forest").isTapped()).isFalse();
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("shuffles their library."));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Player may fail to find")
    void mayFailToFind() {
        setupAndCast();
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("chooses not to take a card"));
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("shuffles their library."));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("No Forest in the library ends the search without prompting and shuffles")
    void noForestInLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new Plains(), new Island(), new GoldenBear()));

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("finds no Forest cards"));
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("shuffles their library."));
    }

    @Test
    @DisplayName("Empty library ends the search without prompting and shuffles")
    void emptyLibrary() {
        setupAndCast();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("library but it is empty"));
        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("shuffles their library."));
    }

    @Test
    @DisplayName("A nonbasic Forest can be found and enters untapped")
    @CardUsed({TropicalIsland.class})
    void findsNonbasicForest() {
        TropicalIsland forest = new TropicalIsland();
        harness.setLibrary(player1, List.of(new Island(), forest));
        setupAndCast();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        GameData gd = harness.getGameData();
        assertThat(findPermanent(player1, "Tropical Island").getCard().getId()).isEqualTo(forest.getId());
        assertThat(findPermanent(player1, "Tropical Island").isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player2, "Tropical Island");
    }

    @Test
    @DisplayName("Only one Forest is put onto the battlefield when several are available")
    void findsExactlyOneForest() {
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second, new Island()));
        setupAndCast();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        GameData gd = harness.getGameData();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(findPermanent(player1, "Forest").getCard().getId()).isEqualTo(second.getId());
        assertThat(gd.playerDecks.get(player1.getId())).contains(first).doesNotContain(second).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Nature's Lore");
    }

    private void setupAndCast() {
        harness.castFromHand(player1, new NaturesLore(), "{1}{G}");
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new Plains(), new Forest(), new Island(), new GoldenBear()));
    }
}
