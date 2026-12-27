package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * Which cards one library search can find, and which of them together: what limits the first card offered, each later one,
 * and what an Opposition Agent's player may choose for the searcher alike. Read by
 * {@code LibrarySearchSupport.stillFindable}. A card with every card name while in a library passes the mana value parts,
 * and is no obstacle to others for different names.
 *
 * @param filter            what each card must match; {@code null} for any card
 * @param manaValue         the mana value each card may have at most, or must have when {@code manaValueExact};
 *                          {@code null} for no bound
 * @param manaValueExact    whether {@code manaValue} is the mana value rather than the greatest one
 * @param totalManaValue    the greatest total mana value of all cards found; {@code null} for no bound
 * @param together          what the cards found must have in common or apart
 * @param entering          whether the cards are to be put onto the battlefield, so that one that can't enter it from
 *                          the zone it is in isn't found (Grafdigger's Cage)
 */
public record SearchLimits(CardPredicate filter, Integer manaValue, boolean manaValueExact, Integer totalManaValue,
                           Together together, boolean entering) {

    /** What the cards one search finds must have in common or apart. */
    public enum Together {
        /** Nothing: "up to two basic land cards". */
        ANYTHING,
        /** "Three cards with different names": no two share a name. */
        DIFFERENT_NAMES,
        /** "Up to four creature cards with different powers". */
        DIFFERENT_POWERS,
        /** "Up to two basic land cards that share a land type". */
        SHARED_LAND_TYPE
    }

    /** Any card. */
    public static final SearchLimits NONE = matching(null);

    public SearchLimits {
        Objects.requireNonNull(together, "together");
    }

    /** Each card {@code filter} matches. */
    public static SearchLimits matching(CardPredicate filter) {
        return new SearchLimits(filter, null, false, null, Together.ANYTHING, false);
    }

    /** These limits on cards found {@code together}. */
    public SearchLimits together(Together together) {
        return new SearchLimits(filter, manaValue, manaValueExact, totalManaValue, together, entering);
    }

    /** These limits on cards that are to be put onto the battlefield. */
    public SearchLimits entering(boolean entering) {
        return new SearchLimits(filter, manaValue, manaValueExact, totalManaValue, together, entering);
    }
}
