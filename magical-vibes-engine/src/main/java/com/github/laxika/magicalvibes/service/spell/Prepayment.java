package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;

/**
 * What a cast notes before it pays its mana, once the card has left its source list (CR 601.2h).
 *
 * @param optionalCosts           the costs of its kicker, buyback and repeated payments with the objects chosen for them
 * @param stackBeforeCastingCosts the stack's size before the casting costs are paid, so triggers those payments
 *                                cause can wait until the spell is cast
 * @param castCharacteristics     the card with the face being cast up, as the payment records it and the stack
 *                                holds it
 */
record Prepayment(CastCosts.OptionalCosts optionalCosts, int stackBeforeCastingCosts,
                  Card castCharacteristics) {
}
