package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * Cards an effect puts onto the battlefield one at a time ("manifest two of them", CR 701.40e, 701.58e), while the entry
 * of the one before asks its player something. Once that one has entered the effect is resolved again and goes on with
 * the others ({@link StackEntry#takeEnteringInTurn}).
 *
 * @param effectIndex the place of the effect in the entry's effects to resolve
 * @param cardIds     the cards that wait, in the order they enter
 */
public record EnteringInTurn(int effectIndex, List<UUID> cardIds) implements EntryProgress {

    public EnteringInTurn {
        cardIds = List.copyOf(cardIds);
    }
}
