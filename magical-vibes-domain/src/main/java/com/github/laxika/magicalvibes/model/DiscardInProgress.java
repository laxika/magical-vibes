package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * The cards {@code playerId} has discarded so far of those they discard as one event ("discards one or more cards").
 */
public record DiscardInProgress(UUID playerId, List<Card> cards) {
}
