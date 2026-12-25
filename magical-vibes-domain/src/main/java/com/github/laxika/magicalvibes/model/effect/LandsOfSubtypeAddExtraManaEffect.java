package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * "Whenever a player taps a land of {@code subtype} for mana, that player adds an additional mana of {@code color}"
 * (High Tide, Chaos Moon), or with {@code youOnly} "whenever you tap ..., add an additional ..." (Molten Tide). A
 * resolution floats it on a player ({@link GrantStaticEffectToPlayerEffect}, "until end of turn"), who controls the
 * triggered mana ability; only floated copies are read ({@code TapTriggers}). A permanent's ability is
 * {@link AddManaWhenTappedForManaEffect} on a trigger narrowed to the subtype.
 */
public record LandsOfSubtypeAddExtraManaEffect(CardSubtype subtype, ManaColor color, boolean youOnly)
        implements CardEffect {

    /** The symmetric form: every player's taps of a land of {@code subtype} add the extra mana. */
    public LandsOfSubtypeAddExtraManaEffect(CardSubtype subtype, ManaColor color) {
        this(subtype, color, false);
    }

    /** "Whenever you tap a [subtype] for mana, add an additional [color]". */
    public static LandsOfSubtypeAddExtraManaEffect forYou(CardSubtype subtype, ManaColor color) {
        return new LandsOfSubtypeAddExtraManaEffect(subtype, color, true);
    }
}
