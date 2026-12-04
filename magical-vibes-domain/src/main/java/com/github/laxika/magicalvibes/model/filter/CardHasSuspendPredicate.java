package com.github.laxika.magicalvibes.model.filter;

/**
 * "Each of those cards that has suspend" (Ecstatic Beauty): a card with a printed suspend ability, its "suspend from
 * hand" ability ({@code ActivatedAbility#isSuspendsSourceFromHand()}), wherever the card is. A card that only gained
 * suspend in exile is not judged by this; {@link CardIsSuspendedPredicate} is "suspended card" (CR 702.62b).
 */
public record CardHasSuspendPredicate() implements CardPredicate {
}
