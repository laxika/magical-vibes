package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * What preventing damage and redirecting it have in common: which damage the effect is about, how much of it, and that
 * it can be used up. Found in force by {@code DamageModifications}.
 */
public sealed interface DamageModification extends CardEffect permits PreventDamageEffect, RedirectDamageEffect {

    /** Which damage it is about. */
    DamageMatch damage();

    /** How much of that damage it prevents or redirects. */
    PreventedAmount amount();

    /** This about {@code newDamage}, as it is in force once resolved. */
    DamageModification inForceAs(DamageMatch newDamage);

    /** What is left of "the next N damage" once {@code used} of it was prevented or redirected; at least 1. */
    DamageModification reducedBy(int used);

    /** Whether it is used up: it is about the next so much damage (CR 615.7), or damage the next time (CR 615.8). */
    default boolean isUsedUp() {
        return amount() instanceof PreventedAmount.Next || amount() instanceof PreventedAmount.NextTime;
    }

    /** The damage "the next N damage" is still about once it is in force. */
    default int left() {
        return ((Fixed) ((PreventedAmount.Next) amount()).amount()).value();
    }
}
