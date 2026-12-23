package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;

import java.util.UUID;

/**
 * The rest of a {@link ReturnCardFromGraveyardEffect} whose card waits for a choice about how it enters (a card name, a
 * card to copy): what the return gives the permanent once it is on the battlefield. The engine inserts it as the next
 * step of the resolving entry; no card has it.
 *
 * @param returnEffect              the return
 * @param controllerId              the player the card was to enter under
 * @param card                      the returned card
 * @param graveyardOwnerId          the player whose graveyard it was in
 * @param plusOneCountersInstructed whether it was instructed to enter with the return's +1/+1 counters
 */
public record FinishGraveyardReturnEffect(ReturnCardFromGraveyardEffect returnEffect, UUID controllerId, Card card,
                                          UUID graveyardOwnerId, boolean plusOneCountersInstructed)
        implements CardEffect {
}
