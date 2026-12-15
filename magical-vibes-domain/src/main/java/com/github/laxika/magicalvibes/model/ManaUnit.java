package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * One kind of mana in a mana pool: its color plus the properties it carries. Equal units are
 * interchangeable, so a pool stores a count per unit. None of these properties changes the mana's type:
 * snow, for instance, is neither a color nor a type of mana (CR 107.4h).
 *
 * @param color      the mana's color, or {@link ManaColor#COLORLESS}
 * @param provenance what produced the mana
 * @param expiry     when the mana empties from the pool if unspent
 */
public record ManaUnit(ManaColor color, ManaProvenance provenance, ManaExpiry expiry) {

    public ManaUnit {
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(expiry, "expiry");
    }

    /** Mana of {@code color} with nothing recorded about its source. */
    public ManaUnit(ManaColor color, ManaExpiry expiry) {
        this(color, ManaProvenance.NONE, expiry);
    }

    /** Ordinary mana of {@code color} that empties at the end of the step or phase. */
    public static ManaUnit plain(ManaColor color) {
        return new ManaUnit(color, ManaExpiry.STEP);
    }

    /** Mana of {@code color} from a source with {@code provenance} that empties at the end of the step or phase. */
    public static ManaUnit of(ManaColor color, ManaProvenance provenance) {
        return new ManaUnit(color, provenance, ManaExpiry.STEP);
    }

    /** Whether the source that produced this mana had {@code trait}. */
    public boolean has(ManaSourceTrait trait) {
        return provenance.has(trait);
    }

    /** This unit with its expiry replaced. */
    public ManaUnit withExpiry(ManaExpiry newExpiry) {
        return new ManaUnit(color, provenance, newExpiry);
    }

    /** This unit with its color replaced, keeping every other property. */
    public ManaUnit withColor(ManaColor newColor) {
        return new ManaUnit(newColor, provenance, expiry);
    }

    /** This unit with its provenance replaced. */
    public ManaUnit withProvenance(ManaProvenance newProvenance) {
        return new ManaUnit(color, newProvenance, expiry);
    }
}
