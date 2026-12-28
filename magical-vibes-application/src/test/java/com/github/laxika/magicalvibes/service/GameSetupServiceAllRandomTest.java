package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.RandomDeckGenerator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class GameSetupServiceAllRandomTest {

    private GameSetupService gameSetupService;
    private GameRegistry gameRegistry;
    private Player creator;
    private Player joiner;

    @BeforeEach
    void setUp() {
        GameTestHarness harness = new GameTestHarness();
        gameSetupService = harness.getGameSetupService();
        gameRegistry = harness.getGameRegistry();
        creator = new Player(UUID.randomUUID(), "Carol");
        joiner = new Player(UUID.randomUUID(), "Dave");
    }

    @Test
    void allRandomGameDealsGeneratedDecksAndIgnoresDeckChoices() {
        GameData gd = gameSetupService.createGame("All Random", creator, "10e-white-theme-deck", true, null, false, DeckFormat.CASUAL);
        gameSetupService.joinGame(gd, joiner, "10e-red-theme-deck");

        assertThat(gd.allRandom).isTrue();
        assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);
        assertThat(gd.playerDeckChoices)
                .containsEntry(creator.getId(), RandomDeckGenerator.RANDOM_DECK_ID)
                .containsEntry(joiner.getId(), RandomDeckGenerator.RANDOM_DECK_ID);

        for (Player player : List.of(creator, joiner)) {
            List<Card> allCards = new ArrayList<>(gd.playerHands.get(player.getId()));
            allCards.addAll(gd.playerDecks.get(player.getId()));

            assertThat(gd.playerHands.get(player.getId())).hasSize(7);
            assertThat(allCards).hasSize(RandomDeckGenerator.DECK_SIZE);
            assertThat(allCards).extracting(Card::getId).doesNotHaveDuplicates();
            assertThat(allCards).allSatisfy(card -> assertThat(card.getOwnerId()).isEqualTo(player.getId()));

            long basicLands = allCards.stream()
                    .filter(c -> c.getSupertypes().contains(CardSupertype.BASIC) && c.hasType(CardType.LAND))
                    .count();
            assertThat(basicLands).isEqualTo(RandomDeckGenerator.LAND_COUNT);
        }

        // The two decks are generated independently — they must not share card instances
        assertThat(gd.playerDecks.get(creator.getId()))
                .isNotSameAs(gd.playerDecks.get(joiner.getId()));

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText).toList()).contains("Carol is playing with a randomly generated deck.")
                .contains("Dave is playing with a randomly generated deck.");

        gameRegistry.remove(gd.id);
    }

    @Test
    void allRandomGameCanRestrictGeneratedDecksToASingleSet() {
        GameData gd = gameSetupService.createGame("Set Random", creator, "10e-white-theme-deck", true, "10E", false, DeckFormat.CASUAL);
        gameSetupService.joinGame(gd, joiner, "10e-red-theme-deck");

        assertThat(gd.allRandom).isTrue();
        assertThat(gd.randomSetCode).isEqualTo("10E");
        assertThat(gd.status).isEqualTo(GameStatus.MULLIGAN);

        for (Player player : List.of(creator, joiner)) {
            List<Card> allCards = new ArrayList<>(gd.playerHands.get(player.getId()));
            allCards.addAll(gd.playerDecks.get(player.getId()));

            assertThat(allCards).hasSize(RandomDeckGenerator.DECK_SIZE);

            // Every non-land card must come from the chosen set. Basic lands are excluded — they
            // always come from the generator's fixed basic-land printings, and the pool holds no
            // other lands.
            assertThat(allCards)
                    .filteredOn(card -> !card.hasType(CardType.LAND))
                    .isNotEmpty()
                    .allSatisfy(card -> assertThat(card.getSetCode()).isEqualTo("10E"));
        }

        gameRegistry.remove(gd.id);
    }

    @Test
    void standardGameStillResolvesPrebuiltDecks() {
        GameData gd = gameSetupService.createGame("Normal", creator, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        gameSetupService.joinGame(gd, joiner, "10e-red-theme-deck");

        assertThat(gd.allRandom).isFalse();
        assertThat(gd.playerDeckChoices)
                .containsEntry(creator.getId(), "10e-white-theme-deck")
                .containsEntry(joiner.getId(), "10e-red-theme-deck");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText).toList()).contains("Carol is playing with 10E White Theme Deck.");

        for (Player player : List.of(creator, joiner)) {
            assertThat(gd.playerHands.get(player.getId())).hasSize(7);
            assertThat(gd.playerDecks.get(player.getId()))
                    .doesNotContainAnyElementsOf(gd.playerHands.get(player.getId()));
        }

        gameRegistry.remove(gd.id);
    }
}
