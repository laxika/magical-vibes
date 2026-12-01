package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Mana of the colors among permanents you control matching {@code predicate}. With {@code oneOfEach}
 * off it is "add one mana of any color among them": the player picks one color (Mox Amber, Plaza of
 * Heroes, Meteor Crater), and with only one color found it is added without asking. With it on it is
 * "for each color among them, add one mana of that color": every color found at once (Bloom Tender,
 * Faeburrow Elder, Tarnation Vista). No color found adds no mana; colorless is not a color.
 *
 * @param predicate the permanents you control whose colors count
 * @param oneOfEach true adds one mana of each color found, false one mana of a chosen one
 */
public record AwardManaOfColorsAmongControlledEffect(PermanentPredicate predicate, boolean oneOfEach)
        implements ManaProducingEffect {

    /** "Add one mana of any color among [matching permanents] you control." */
    public static AwardManaOfColorsAmongControlledEffect oneChosenColor(PermanentPredicate predicate) {
        return new AwardManaOfColorsAmongControlledEffect(predicate, false);
    }

    /** "For each color among [matching permanents] you control, add one mana of that color." */
    public static AwardManaOfColorsAmongControlledEffect oneOfEachColor(PermanentPredicate predicate) {
        return new AwardManaOfColorsAmongControlledEffect(predicate, true);
    }
}
