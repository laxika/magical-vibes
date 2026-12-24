package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.InCopies;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The turns that have ended, as far back as a question can reach: "last turn" (the turn before this one, whoever's it
 * was), "during their last turn" and "since your last turn". Each is the {@link TurnHistory} of that turn, so a
 * question about it is asked the way it is asked about this turn.
 *
 * <p>Immutable. A turn is dropped once every player has had a later one, as no question reaches past the last turn of
 * the player it asks about.
 */
@InCopies(value = InCopies.Treatment.SHARED, why = "Immutable: a turn that ends makes another one.")
public final class PastTurns {

    /**
     * A turn that has ended.
     *
     * @param activePlayerIds the players whose turn it was: one, or each player who took part in it when the players
     *                        took their phases sequentially
     * @param history         everything that happened during it
     */
    public record PastTurn(Set<UUID> activePlayerIds, TurnHistory history) {

        public PastTurn {
            activePlayerIds = Set.copyOf(activePlayerIds);
            Objects.requireNonNull(history, "history");
        }
    }

    /** No turn has ended in this game. */
    public static final PastTurns NONE = new PastTurns(List.of());

    /** Newest first. */
    private final List<PastTurn> turns;

    private PastTurns(List<PastTurn> turns) {
        this.turns = turns;
    }

    /** These turns and {@code turn}, which has just ended, without those none of {@code playerIds} still needs. */
    public PastTurns withEnded(PastTurn turn, Collection<UUID> playerIds) {
        List<PastTurn> kept = new ArrayList<>();
        List<UUID> waiting = new ArrayList<>(playerIds);
        kept.add(turn);
        waiting.removeAll(turn.activePlayerIds());
        for (PastTurn earlier : turns) {
            if (waiting.isEmpty()) {
                break;
            }
            kept.add(earlier);
            waiting.removeAll(earlier.activePlayerIds());
        }
        return new PastTurns(List.copyOf(kept));
    }

    /** The turns kept, newest first. */
    public List<PastTurn> newestFirst() {
        return turns;
    }

    /** What happened last turn, the turn before this one: nothing during the game's first turn. */
    public TurnHistory lastTurn() {
        return turns.isEmpty() ? TurnHistory.EMPTY : turns.getFirst().history();
    }

    /** What happened during the last turn of {@code playerId} that has ended: nothing before one has. */
    public TurnHistory lastTurnOf(UUID playerId) {
        int index = indexOfLastTurnOf(playerId);
        return index < 0 ? TurnHistory.EMPTY : turns.get(index).history();
    }

    /** Whether a turn of {@code playerId} has ended. */
    public boolean hasTurnOf(UUID playerId) {
        return indexOfLastTurnOf(playerId) >= 0;
    }

    /** What happened in each turn that ended after the last turn of {@code playerId} did, newest first. */
    public List<TurnHistory> afterLastTurnOf(UUID playerId) {
        int index = indexOfLastTurnOf(playerId);
        return histories(index < 0 ? turns.size() : index);
    }

    /**
     * What happened in each ended turn since the last turn of {@code playerId} began, newest first: that turn and the
     * later ones, or every turn of the game when the player hasn't had one.
     */
    public List<TurnHistory> sinceLastTurnOfBegan(UUID playerId) {
        int index = indexOfLastTurnOf(playerId);
        return histories(index < 0 ? turns.size() : index + 1);
    }

    private List<TurnHistory> histories(int newest) {
        return turns.subList(0, newest).stream().map(PastTurn::history).toList();
    }

    private int indexOfLastTurnOf(UUID playerId) {
        for (int i = 0; playerId != null && i < turns.size(); i++) {
            if (turns.get(i).activePlayerIds().contains(playerId)) {
                return i;
            }
        }
        return -1;
    }
}
