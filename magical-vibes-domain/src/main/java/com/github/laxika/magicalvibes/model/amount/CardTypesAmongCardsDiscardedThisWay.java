package com.github.laxika.magicalvibes.model.amount;

/**
 * "A card for each card type among cards discarded this way" (Kefka, Court Mage): the number of distinct card types
 * among the cards the resolving entry's most recent {@code StepKind.DISCARD} step discarded, each card as it is now
 * wherever it went: a card a replacement put somewhere other than a graveyard was still discarded this way. 0 outside
 * a resolution.
 */
public record CardTypesAmongCardsDiscardedThisWay() implements DynamicAmount {
}
