package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GameTestHarnessTest {

    @RepeatedTest(20)
    @DisplayName("Both players start with seven cards and no instant, whatever the shuffle; the instant is the last card of the library")
    void noShuffleDealsAnInstant() {
        GameTestHarness harness = new GameTestHarness();
        GameData gd = harness.getGameData();

        for (Player player : List.of(harness.getPlayer1(), harness.getPlayer2())) {
            List<Card> hand = gd.playerHands.get(player.getId());
            List<Card> library = gd.playerDecks.get(player.getId());

            assertThat(hand).hasSize(7).noneMatch(card -> card.hasType(CardType.INSTANT));
            assertThat(library.getLast().hasType(CardType.INSTANT)).isTrue();
            assertThat(library.subList(0, library.size() - 1)).noneMatch(card -> card.hasType(CardType.INSTANT));
        }
    }
}
