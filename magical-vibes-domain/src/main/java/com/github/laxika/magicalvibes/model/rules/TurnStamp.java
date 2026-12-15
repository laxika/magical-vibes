package com.github.laxika.magicalvibes.model.rules;

import java.util.UUID;

/**
 * The turn a {@link RulesEventBatch} belongs to, taken as the batch closes.
 *
 * @param turnSerial     the game's turn-records serial ({@code GameData.beginTurnRecords} bumps it as each turn's
 *                       records begin), so a batch closed in one turn and drained in the next is told apart
 * @param activePlayerId the active player as the batch closed, or {@code null} before the game has one
 */
public record TurnStamp(long turnSerial, UUID activePlayerId) {

    /** The stamp of a batch made outside any game, such as a test's or one of a log made without a turn source. */
    public static final TurnStamp NONE = new TurnStamp(0, null);
}
