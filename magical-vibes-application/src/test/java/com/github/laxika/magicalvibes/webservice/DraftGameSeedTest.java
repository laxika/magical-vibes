package com.github.laxika.magicalvibes.webservice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameSeeds;
import com.github.laxika.magicalvibes.service.event.GameEventDispatcher;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The games of a draft")
class DraftGameSeedTest {

    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    /** A draft service of a server that was just started with the seed 42 in its configuration. */
    private static DraftService startedServer() {
        return new DraftService(null, new GameRegistry(), null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, new GameMutationCoordinator(new GameEventDispatcher(List.of())), null,
                new GameSeeds(new MockEnvironment().withProperty("magicalvibes.game.seed", "42")));
    }

    private GameData newGame(DraftService drafts) {
        return ReflectionTestUtils.invokeMethod(drafts, "createDraftGame", "Draft", first, "Alice", second, "Bob",
                deck("a"), deck("b"), UUID.randomUUID(), Set.of());
    }

    private static List<Card> deck(String prefix) {
        return new ArrayList<>(IntStream.range(0, 40).mapToObj(i -> {
            Card card = new Card();
            card.setName(prefix + i);
            return card;
        }).toList());
    }

    private static List<List<String>> cards(GameData game) {
        return game.orderedPlayerIds.stream().flatMap(player ->
                        List.of(game.playerHands.get(player), game.playerDecks.get(player)).stream())
                .map(cards -> cards.stream().map(Card::getName).toList()).toList();
    }

    @Test
    @DisplayName("Two servers with the same seed deal the same hands and choose the same starting player")
    void seedDecidesTheStart() {
        DraftService server = startedServer();
        DraftService again = startedServer();
        List<List<List<String>>> games = new ArrayList<>();
        Set<UUID> starters = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            GameData game = newGame(server);
            GameData repeated = newGame(again);

            assertThat(repeated.random.seed()).isEqualTo(game.random.seed());
            assertThat(cards(repeated)).isEqualTo(cards(game));
            assertThat(repeated.startingPlayerId).isEqualTo(game.startingPlayerId);
            games.add(cards(game));
            starters.add(game.startingPlayerId);
        }

        assertThat(games).doesNotHaveDuplicates();
        assertThat(starters).containsExactlyInAnyOrder(first, second);
    }
}
