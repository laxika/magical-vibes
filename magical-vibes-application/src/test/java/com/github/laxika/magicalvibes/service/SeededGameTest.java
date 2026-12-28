package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.RandomDeckGenerator;
import com.github.laxika.magicalvibes.cards.s.Shahrazad;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.env.MockEnvironment;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/** What a game's seed decides. Cards are compared by name: their ids are new in every game. */
@Tag("scryfall")
@DisplayName("A game with a seed can be played again")
class SeededGameTest {

    private static final long SEED = 42;

    /** Each player's hand, then their library. */
    private static List<List<String>> cards(GameData game) {
        List<List<String>> cards = new ArrayList<>();
        for (UUID player : game.orderedPlayerIds) {
            cards.add(game.playerHands.get(player).stream().map(Card::getName).toList());
            cards.add(game.playerDecks.get(player).stream().map(Card::getName).toList());
        }
        return cards;
    }

    /** The cards of a game played from {@code seed} after {@code actions}. */
    private static List<List<String>> played(long seed, Consumer<GameTestHarness> actions) {
        GameTestHarness harness = new GameTestHarness(seed);
        actions.accept(harness);
        return cards(harness.getGameData());
    }

    /** A setup service of a server that was just started with {@link #SEED} in its configuration. */
    private static GameSetupService startedServer() {
        ApplicationContext context = GameTestEngineContext.get();
        return new GameSetupService(context.getBean(GameRegistry.class),
                new GameSeeds(new MockEnvironment().withProperty(GameSeeds.PROPERTY, String.valueOf(SEED))),
                context.getBeanProvider(CustomDeckSource.class),
                context.getBean(GameMutationCoordinator.class), context.getBean(GameLogService.class),
                context.getBean(CardCatalog.class), context.getBean(RandomDeckGenerator.class),
                context.getBean(RulesEventPipeline.class));
    }

    private static GameData newGame(GameSetupService setup, boolean allRandom) {
        return newGame(setup, allRandom, "10e-white-theme-deck");
    }

    private static GameData newGame(GameSetupService setup, boolean allRandom, String deckId) {
        GameData game = setup.createGame("Seeded", new Player(UUID.randomUUID(), "Carol"), deckId, allRandom, null, false, DeckFormat.CASUAL);
        setup.joinGame(game, new Player(UUID.randomUUID(), "Dave"), deckId);
        GameTestEngineContext.get().getBean(GameRegistry.class).remove(game.id);
        return game;
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @DisplayName("Two servers with the same seed deal the same decks and hands and choose the same starting player")
    void configuredSeedDecidesTheStart(boolean allRandom) {
        GameSetupService first = startedServer();
        GameSetupService second = startedServer();
        List<List<List<String>>> games = new ArrayList<>();
        Set<Integer> starters = new HashSet<>();

        for (int i = 0; i < 12; i++) {
            GameData game = newGame(first, allRandom);
            GameData again = newGame(second, allRandom);

            assertThat(game.random.seed()).isEqualTo(again.random.seed());
            assertThat(cards(again)).isEqualTo(cards(game));
            int starter = game.orderedPlayerIds.indexOf(game.startingPlayerId);
            assertThat(again.orderedPlayerIds.indexOf(again.startingPlayerId)).isEqualTo(starter);
            games.add(cards(game));
            starters.add(starter);
        }

        assertThat(games).as("each game of one server is another one").doesNotHaveDuplicates();
        assertThat(starters).containsExactlyInAnyOrder(0, 1);
    }

    @Test
    @DisplayName("The first game of a server gets exactly the configured seed")
    void firstGameHasTheConfiguredSeed() {
        assertThat(newGame(startedServer(), false).random.seed()).isEqualTo(SEED);
    }

    @Test
    @DisplayName("Random decks two players choose for an ordinary game follow from its seed")
    void chosenRandomDecksRepeat() {
        GameData game = newGame(startedServer(), false, RandomDeckGenerator.RANDOM_DECK_ID);
        GameData again = newGame(startedServer(), false, RandomDeckGenerator.RANDOM_DECK_ID);

        assertThat(cards(again)).isEqualTo(cards(game));
        assertThat(cards(game).get(1)).isNotEqualTo(cards(game).get(3));
    }

    @Test
    @DisplayName("A mulligan deals the same new hand again, and another seed another one")
    void mulligansRepeat() {
        Consumer<GameTestHarness> mulligan = harness ->
                harness.getGameService().mulligan(harness.getGameData(), harness.getPlayer1());

        assertThat(played(SEED, mulligan)).isEqualTo(played(SEED, mulligan)).isNotEqualTo(played(SEED + 1, mulligan))
                .isNotEqualTo(played(SEED, harness -> { }));
    }

    @Test
    @DisplayName("A shuffle during the game gives the same library again, and shuffling twice another one")
    void shufflesRepeat() {
        Consumer<GameTestHarness> shuffle = harness -> harness.inMutationScope(() ->
                LibraryShuffleHelper.shuffleLibrary(harness.getGameData(), harness.getPlayer1().getId()));

        assertThat(played(SEED, shuffle)).isEqualTo(played(SEED, shuffle))
                .isNotEqualTo(played(SEED, shuffle.andThen(shuffle)));
    }

    @Test
    @DisplayName("A subgame and the libraries shuffled as it ends follow from the main game's seed")
    void subgamesRepeat() {
        List<List<List<String>>> runs = new ArrayList<>();
        for (int run = 0; run < 2; run++) {
            GameTestHarness harness = new GameTestHarness(SEED);
            GameData game = harness.getGameData();
            harness.skipMulligan();
            harness.forceActivePlayer(harness.getPlayer1());
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setHand(harness.getPlayer1(), List.of(new Shahrazad()));
            harness.addMana(harness.getPlayer1(), ManaColor.WHITE, 2);
            harness.castAndResolveSorcery(harness.getPlayer1(), 0, 0);
            GameData subgame = game.session.active();
            assertThat(subgame).isNotSameAs(game);
            assertThat(subgame.random).isNotSameAs(game.random);
            List<List<String>> cards = new ArrayList<>(cards(subgame));
            cards.add(List.of(String.valueOf(subgame.orderedPlayerIds.indexOf(subgame.startingPlayerId))));
            harness.getGameService().surrender(subgame, harness.getPlayer2());
            assertThat(game.session.active()).isSameAs(game);
            cards.addAll(cards(game));
            runs.add(cards);
        }

        assertThat(runs.get(1)).isEqualTo(runs.get(0));
    }
}
