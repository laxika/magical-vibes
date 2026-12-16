package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * One kind of mana in a mana pool: its color plus the properties it carries. Equal units are
 * interchangeable, so a pool stores a count per unit. None of these properties changes the mana's type
 * (CR 106.6): snow, for instance, is neither a color nor a type of mana (CR 107.4h).
 *
 * @param color       the mana's color, or {@link ManaColor#COLORLESS}
 * @param restriction what the mana may be spent on, or {@code null} when it may be spent on anything
 * @param riders      what the mana does for the spell or ability it is spent on; usually empty
 * @param provenance  what produced the mana
 * @param expiry      when the mana empties from the pool if unspent
 */
public record ManaUnit(ManaColor color, ManaRestriction restriction, Set<ManaRider> riders,
                       ManaProvenance provenance, ManaExpiry expiry) {

    public ManaUnit {
        Objects.requireNonNull(color, "color");
        riders = riders == null || riders.isEmpty() ? Set.of() : Set.copyOf(riders);
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(expiry, "expiry");
    }

    /** Unrestricted mana of {@code color} without riders from a source with {@code provenance}. */
    public ManaUnit(ManaColor color, ManaProvenance provenance, ManaExpiry expiry) {
        this(color, null, Set.of(), provenance, expiry);
    }

    /** Unrestricted mana of {@code color} with nothing recorded about its source. */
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

    /** Whether this mana may be spent on anything (it carries no restriction). */
    public boolean isUnrestricted() {
        return restriction == null;
    }

    /** Whether this mana carries {@code rider}. */
    public boolean has(ManaRider rider) {
        return riders.contains(rider);
    }

    /** This unit with its expiry replaced. */
    public ManaUnit withExpiry(ManaExpiry newExpiry) {
        return new ManaUnit(color, restriction, riders, provenance, newExpiry);
    }

    /** This unit with its color replaced, keeping every other property. */
    public ManaUnit withColor(ManaColor newColor) {
        return new ManaUnit(newColor, restriction, riders, provenance, expiry);
    }

    /** This unit with its provenance replaced. */
    public ManaUnit withProvenance(ManaProvenance newProvenance) {
        return new ManaUnit(color, restriction, riders, newProvenance, expiry);
    }

    /** This unit with its restriction replaced; {@code null} makes it unrestricted. */
    public ManaUnit withRestriction(ManaRestriction newRestriction) {
        return new ManaUnit(color, newRestriction, riders, provenance, expiry);
    }

    /** This unit with its riders replaced. */
    public ManaUnit withRiders(Set<ManaRider> newRiders) {
        return new ManaUnit(color, restriction, newRiders, provenance, expiry);
    }

    /** This unit also carrying {@code rider}. */
    public ManaUnit withRider(ManaRider rider) {
        if (riders.contains(rider)) {
            return this;
        }
        HashSet<ManaRider> more = new HashSet<>(riders);
        more.add(rider);
        return new ManaUnit(color, restriction, more, provenance, expiry);
    }
}
