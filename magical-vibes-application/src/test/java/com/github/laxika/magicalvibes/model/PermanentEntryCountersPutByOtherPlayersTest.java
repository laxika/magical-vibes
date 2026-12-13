package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PermanentEntryCountersPutByOtherPlayersTest {

    private final UUID opponentId = UUID.randomUUID();
    private final Permanent entering = new Permanent(new Card());

    @Test
    @DisplayName("Counters another player is to put are kept by that player, apart from its own entry counters")
    void instructedCountersAreKeptByPlayer() {
        entering.enterWithCountersPutBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 2);
        entering.enterWithCountersPutBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 1);
        entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(entering.takeEntryCountersPutByOtherPlayers())
                .isEqualTo(Map.of(opponentId, Map.of(CounterType.PLUS_ONE_PLUS_ONE, 3)));
        assertThat(entering.takeEntryCountersPutByOtherPlayers()).isEmpty();
        assertThat(entering.takeInstructedEntryCounters()).isEqualTo(Map.of(CounterType.PLUS_ONE_PLUS_ONE, 1));
    }

    @Test
    @DisplayName("Putting no counters instructs nothing, and a wildcard counter type is refused")
    void noneOrWildcardCountersAreNotInstructed() {
        entering.enterWithCountersPutBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 0);

        assertThat(entering.takeEntryCountersPutByOtherPlayers()).isEmpty();
        assertThatThrownBy(() -> entering.enterWithCountersPutBy(opponentId, CounterType.ANY, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A later correction of a player's placed counters adjusts the record, never below zero")
    void placedCountersCanBeCorrected() {
        entering.recordEntryCountersPlacedBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 4);
        entering.recordEntryCountersPlacedBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, -1);

        assertThat(entering.takeEntryCountersPlacedByOtherPlayers())
                .isEqualTo(Map.of(opponentId, Map.of(CounterType.PLUS_ONE_PLUS_ONE, 3)));

        entering.recordEntryCountersPlacedBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 1);
        entering.recordEntryCountersPlacedBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, -2);
        assertThat(entering.takeEntryCountersPlacedByOtherPlayers()).isEmpty();
    }

    @Test
    @DisplayName("A copy of the entering permanent keeps what other players are to put and have put")
    void copyKeepsBothRecords() {
        entering.enterWithCountersPutBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 2);
        entering.recordEntryCountersPlacedBy(opponentId, CounterType.PLUS_ONE_PLUS_ONE, 1);

        Permanent copy = new Permanent(entering);

        assertThat(copy.takeEntryCountersPutByOtherPlayers())
                .isEqualTo(Map.of(opponentId, Map.of(CounterType.PLUS_ONE_PLUS_ONE, 2)));
        assertThat(copy.takeEntryCountersPlacedByOtherPlayers())
                .isEqualTo(Map.of(opponentId, Map.of(CounterType.PLUS_ONE_PLUS_ONE, 1)));
        assertThat(entering.takeEntryCountersPutByOtherPlayers()).isNotEmpty();
    }
}
