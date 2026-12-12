package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * Until end of turn, whenever a player taps a land of {@code subtype} for mana, that player adds
 * an additional mana of {@code color}. Symmetric by default — it applies to every player (Chaos Moon's odd branch,
 * "whenever a player taps a Mountain for mana, that player adds an additional {R}"); with {@code youOnly} it applies
 * only to taps by the effect's controller (Molten Tide, "whenever you tap a Mountain for mana, add an additional {R}").
 *
 * <p>The resolution makes a floating effect on the controller (CR 611.2a) that lasts until end of turn, applied by
 * {@code TapTriggers} (a land tapped for mana).
 * For the permanent, static version use {@link AddManaWhenTappedForManaEffect} on a trigger narrowed to the subtype.
 */
public record LandsOfSubtypeAddExtraManaUntilEndOfTurnEffect(CardSubtype subtype, ManaColor color, boolean youOnly)
        implements CardEffect {

    /** The symmetric form: every player's taps of a land of {@code subtype} add the extra mana. */
    public LandsOfSubtypeAddExtraManaUntilEndOfTurnEffect(CardSubtype subtype, ManaColor color) {
        this(subtype, color, false);
    }

    /** "Until end of turn, whenever you tap a [subtype] for mana, add an additional [color]". */
    public static LandsOfSubtypeAddExtraManaUntilEndOfTurnEffect forYou(CardSubtype subtype, ManaColor color) {
        return new LandsOfSubtypeAddExtraManaUntilEndOfTurnEffect(subtype, color, true);
    }
}
