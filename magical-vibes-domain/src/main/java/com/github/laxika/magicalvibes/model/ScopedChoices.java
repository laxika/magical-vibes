package com.github.laxika.magicalvibes.model;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * What one {@link LinkedScope} of a permanent's abilities chose: the "as this enters, choose …" results and the choices
 * its abilities made at resolution, read by the abilities that refer to "the chosen color", "the chosen name" and the
 * like. A permanent keeps one per scope ({@link Permanent#choicesFor(String)}), so a copy reads only what was chosen for
 * its copied abilities (CR 707.7) and a gained ability only what was chosen for the abilities gained with it; a choice
 * no ability of the scope made is undefined and its reader does nothing (CR 607.5a). Immutable: derive one with its
 * {@code with...} methods.
 *
 * @param color              the single color chosen; {@code null} when none was, or when several were (Tablet of the
 *                           Guilds keeps them in {@code colors} only)
 * @param colors             every color chosen, including {@code color}
 * @param colorChoiceMade    whether a color choice was completed, an optional empty one included
 * @param colorTimestamp     the CR 613.7 timestamp of the latest color choice, for a "becomes the chosen color" effect
 *                           (Puca's Eye), which is created when the choice is made
 * @param name               the card name chosen
 * @param namesAtResolution  names chosen by resolving abilities during this battlefield visit
 * @param secondName         the second card name chosen when two players each name one (Null Chamber: the controller's
 *                           pick is {@code name}, the opponent's is here)
 * @param subtype            the subtype chosen
 * @param secondSubtype      the second subtype chosen when the card chooses two (Illusionary Terrain)
 * @param cardType           the card type chosen
 * @param number             the number chosen or noted (Shapeshifter, a noted life total); 0 until one is
 * @param manaValueParity    the mana value parity chosen
 */
public record ScopedChoices(CardColor color, Set<CardColor> colors, boolean colorChoiceMade, long colorTimestamp,
                            String name, Set<String> namesAtResolution, String secondName, CardSubtype subtype,
                            CardSubtype secondSubtype, CardType cardType, int number,
                            ManaValueParity manaValueParity) {

    /** No choice made. */
    public static final ScopedChoices NONE = new ScopedChoices(null, Set.of(), false, 0L, null, Set.of(), null, null,
            null, null, 0, null);

    public ScopedChoices {
        colors = colors.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(colors));
        namesAtResolution = Set.copyOf(namesAtResolution);
    }

    /** These choices with {@code chosen} as the single chosen color ({@code null} clears the colors). */
    public ScopedChoices withColor(CardColor chosen) {
        return new ScopedChoices(chosen, chosen == null ? Set.of() : Set.of(chosen), colorChoiceMade, colorTimestamp,
                name, namesAtResolution, secondName, subtype, secondSubtype, cardType, number, manaValueParity);
    }

    /** These choices with {@code chosen} as every chosen color, keeping {@code color}. */
    public ScopedChoices withColors(Collection<CardColor> chosen) {
        return new ScopedChoices(color, chosen.isEmpty() ? Set.of() : EnumSet.copyOf(chosen), colorChoiceMade,
                colorTimestamp, name, namesAtResolution, secondName, subtype, secondSubtype, cardType, number,
                manaValueParity);
    }

    public ScopedChoices withColorChoiceMade(boolean made) {
        return new ScopedChoices(color, colors, made, colorTimestamp, name, namesAtResolution, secondName, subtype,
                secondSubtype, cardType, number, manaValueParity);
    }

    public ScopedChoices withColorTimestamp(long timestamp) {
        return new ScopedChoices(color, colors, colorChoiceMade, timestamp, name, namesAtResolution, secondName,
                subtype, secondSubtype, cardType, number, manaValueParity);
    }

    public ScopedChoices withName(String chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, chosen, namesAtResolution,
                secondName, subtype, secondSubtype, cardType, number, manaValueParity);
    }

    /** These choices with {@code chosen} added to the names chosen at resolution. */
    public ScopedChoices withNameChosenAtResolution(String chosen) {
        Set<String> names = new HashSet<>(namesAtResolution);
        names.add(chosen);
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, names, secondName, subtype,
                secondSubtype, cardType, number, manaValueParity);
    }

    public ScopedChoices withSecondName(String chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, chosen,
                subtype, secondSubtype, cardType, number, manaValueParity);
    }

    public ScopedChoices withSubtype(CardSubtype chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                chosen, secondSubtype, cardType, number, manaValueParity);
    }

    public ScopedChoices withSecondSubtype(CardSubtype chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                subtype, chosen, cardType, number, manaValueParity);
    }

    public ScopedChoices withCardType(CardType chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                subtype, secondSubtype, chosen, number, manaValueParity);
    }

    public ScopedChoices withNumber(int chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                subtype, secondSubtype, cardType, chosen, manaValueParity);
    }

    public ScopedChoices withManaValueParity(ManaValueParity chosen) {
        return new ScopedChoices(color, colors, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                subtype, secondSubtype, cardType, number, chosen);
    }
}
