package com.github.laxika.magicalvibes.model.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PastTurnsTest {

    private final UUID player = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();
    private final List<UUID> players = List.of(player, opponent);

    @Test
    @DisplayName("Before any turn has ended, last turn holds nothing and no player has had a turn")
    void noTurnEnded() {
        assertThat(PastTurns.NONE.lastTurn().isEmpty()).isTrue();
        assertThat(PastTurns.NONE.lastTurnOf(player).isEmpty()).isTrue();
        assertThat(PastTurns.NONE.hasTurnOf(player)).isFalse();
        assertThat(PastTurns.NONE.afterLastTurnOf(player)).isEmpty();
    }

    @Test
    @DisplayName("Last turn is the latest one whoever's it was, and each player's last turn is the latest of their own")
    void lastTurns() {
        TurnHistory own = turn();
        TurnHistory first = turn();
        TurnHistory second = turn();
        PastTurns turns = PastTurns.NONE.withEnded(ended(own, player), players)
                .withEnded(ended(first, opponent), players).withEnded(ended(second, opponent), players);

        assertThat(turns.lastTurn()).isSameAs(second);
        assertThat(turns.lastTurnOf(opponent)).isSameAs(second);
        assertThat(turns.lastTurnOf(player)).isSameAs(own);
        assertThat(turns.afterLastTurnOf(player)).containsExactly(second, first);
        assertThat(turns.sinceLastTurnOfBegan(player)).containsExactly(second, first, own);
        assertThat(turns.afterLastTurnOf(opponent)).isEmpty();
    }

    @Test
    @DisplayName("The turns before the last turn of the player who waited longest are dropped")
    void dropsTurnsNoQuestionReaches() {
        TurnHistory latest = turn();
        PastTurns turns = PastTurns.NONE.withEnded(ended(turn(), player), players)
                .withEnded(ended(turn(), opponent), players).withEnded(ended(latest, player), players);

        assertThat(turns.newestFirst()).hasSize(2);
        assertThat(turns.lastTurnOf(player)).isSameAs(latest);
    }

    @Test
    @DisplayName("Every turn is kept while a player hasn't had one")
    void keepsTurnsUntilEachPlayerHasHadOne() {
        PastTurns turns = PastTurns.NONE.withEnded(ended(turn(), player), players)
                .withEnded(ended(turn(), player), players);

        assertThat(turns.sinceLastTurnOfBegan(opponent)).hasSize(2);
        assertThat(turns.hasTurnOf(opponent)).isFalse();
    }

    @Test
    @DisplayName("A turn whose phases the players took sequentially is the last turn of each of them")
    void sequentialTurnIsEachPlayersLast() {
        TurnHistory shared = turn();
        PastTurns turns = PastTurns.NONE.withEnded(
                new PastTurns.PastTurn(Set.of(player, opponent), shared), players);

        assertThat(turns.lastTurnOf(player)).isSameAs(shared);
        assertThat(turns.lastTurnOf(opponent)).isSameAs(shared);
    }

    private TurnHistory turn() {
        return TurnHistory.EMPTY.append(new LifeEvent.Lost(player, 1), player);
    }

    private static PastTurns.PastTurn ended(TurnHistory history, UUID playerId) {
        return new PastTurns.PastTurn(Set.of(playerId), history);
    }
}
