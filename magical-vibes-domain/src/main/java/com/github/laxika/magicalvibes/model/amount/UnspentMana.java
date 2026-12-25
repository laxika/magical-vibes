package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * The amount of unspent mana in the controller's mana pool.
 *
 * @param color the color counted, or {@code null} for all of it
 */
public record UnspentMana(ManaColor color) implements DynamicAmount {

    /** "The amount of unspent mana you have", whatever its color. */
    public static UnspentMana ofAnyKind() {
        return new UnspentMana(null);
    }
}
