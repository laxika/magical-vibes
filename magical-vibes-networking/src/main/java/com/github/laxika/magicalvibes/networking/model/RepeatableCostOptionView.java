package com.github.laxika.magicalvibes.networking.model;

/**
 * One mana payment of a card's cost it may pay any number of times (multikicker, a later offspring instance, squad), as
 * the client offers it: the cast request names each payment by {@code manaCost} in
 * {@code PlayCardRequest.repeatedAdditionalCosts}, once per time it is paid (CR 601.2b).
 *
 * @param manaCost    the mana paid each time
 * @param maxPayments the most times it may be paid, {@link Integer#MAX_VALUE} for no limit
 * @param multikicker whether each payment is a multikicker payment (CR 702.33c)
 */
public record RepeatableCostOptionView(String manaCost, int maxPayments, boolean multikicker) {
}
