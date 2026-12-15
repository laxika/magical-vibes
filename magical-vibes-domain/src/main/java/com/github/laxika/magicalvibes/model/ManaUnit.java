package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * One kind of mana in a mana pool: its color plus the properties it carries. Equal units are
 * interchangeable, so a pool stores a count per unit. Properties such as how long the mana lasts
 * don't change the mana's type (CR 106.6).
 *
 * @param color  the mana's color, or {@link ManaColor#COLORLESS}
 * @param expiry when the mana empties from the pool if unspent
 */
public record ManaUnit(ManaColor color, ManaExpiry expiry) {

    public ManaUnit {
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(expiry, "expiry");
    }

    /** Ordinary mana of {@code color} that empties at the end of the step or phase. */
    public static ManaUnit plain(ManaColor color) {
        return new ManaUnit(color, ManaExpiry.STEP);
    }

    /** This unit with its expiry replaced. */
    public ManaUnit withExpiry(ManaExpiry newExpiry) {
        return new ManaUnit(color, newExpiry);
    }
}
