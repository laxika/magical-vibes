package com.github.laxika.magicalvibes.testutil;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GameTestHarnessConcurrentGamesTest {

    @Test
    @DisplayName("A game started alongside others leaves them registered, and is gone once removed")
    void gamesLiveSideBySide() {
        GameTestHarness first = GameTestHarness.alongsideOtherGames();
        GameTestHarness second = GameTestHarness.alongsideOtherGames();

        assertThat(second.getGameRegistry().get(first.getGameData().id)).isSameAs(first.getGameData());
        assertThat(second.getGameRegistry().get(second.getGameData().id)).isSameAs(second.getGameData());
        assertThat(first.getConn1().getId()).isNotEqualTo(second.getConn1().getId());

        first.removeGame();

        assertThat(second.getGameRegistry().get(first.getGameData().id)).isNull();
        assertThat(second.getGameRegistry().get(second.getGameData().id)).isSameAs(second.getGameData());
        second.removeGame();
    }

    @Test
    @DisplayName("An ordinary harness drops every other game from the shared services")
    void ordinaryHarnessResets() {
        GameTestHarness other = GameTestHarness.alongsideOtherGames();

        GameTestHarness ordinary = new GameTestHarness();

        assertThat(ordinary.getGameRegistry().get(other.getGameData().id)).isNull();
    }
}
