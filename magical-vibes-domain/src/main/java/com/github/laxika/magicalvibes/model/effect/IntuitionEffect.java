package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Search your library for three cards and reveal them" (Intuition), "search your library for exactly two cards not
 * named Burning-Rune Demon that have different names. If you do, reveal those cards" (Burning-Rune Demon), "search
 * your library and graveyard for up to four creature cards with different names that each have mana value X or less
 * and reveal them" (Ecological Appreciation): the controller searches their own library, and with
 * {@code alsoGraveyard} their graveyard with it, through a {@code PendingInteraction.IntuitionSearchChoice} (one choice
 * over both zones) and reveals what they find. The found cards stay where they are (CR 701.20b) and are the step's
 * {@code StepKind.SEARCH} and {@code StepKind.REVEAL} result, so "an opponent chooses one of them", "put that card into
 * your hand and the rest into your graveyard" and "then shuffle" are later steps over
 * {@code Subjects.revealedThisWay()} and {@code ShuffleLibraryEffect}. The step records the search (CR 701.23a); a
 * prevented search finds nothing in the library, leaving the graveyard to search; Aven Mindcensor limits the library
 * to its top cards; under Opposition Agent its controller makes the whole choice and every found card, the graveyard's
 * too, is exiled instead of revealed, playable by the Agent's controller (the Opposition Agent rulings).
 *
 * <p>Searching for a quantity alone finds that many, as many as the library has if fewer (CR 701.23d); a search with
 * a {@code filter} or {@code differentNames} may find none (CR 701.23b), "exactly" finds either none or
 * {@code count}, and "up to" ({@code upTo}) any number from none to {@code count}. A "mana value X or less" filter is a
 * {@code CardManaValueAtMostAmountPredicate} over {@code XValue}, bound as the step resolves.
 *
 * @param count          how many cards are found (the most, with {@code upTo})
 * @param filter         which cards may be found; {@code null} for any card
 * @param differentNames whether the cards found must have different names ("exactly two cards ... that have
 *                       different names")
 * @param upTo           "up to [count]": fewer, or none, may be found
 * @param alsoGraveyard  "search your library and graveyard": the controller's graveyard is searched with the library,
 *                       in the same choice
 */
public record IntuitionEffect(int count, CardPredicate filter, boolean differentNames, boolean upTo,
                              boolean alsoGraveyard) implements CardEffect {

    public IntuitionEffect {
        if (count < 1) {
            throw new IllegalArgumentException("A search finds at least one card: " + count);
        }
    }

    /** "Search your library for [count] cards and reveal them". */
    public static IntuitionEffect cards(int count) {
        return new IntuitionEffect(count, null, false, false, false);
    }

    /** "Search your library for exactly [count] [filter] cards that have different names ... reveal those cards". */
    public static IntuitionEffect exactlyDifferentlyNamed(int count, CardPredicate filter) {
        return new IntuitionEffect(count, filter, true, false, false);
    }

    /** "Search your library for up to [count] [filter] cards with different names and reveal them". */
    public static IntuitionEffect upToDifferentlyNamed(int count, CardPredicate filter) {
        return new IntuitionEffect(count, filter, true, true, false);
    }

    /** This search over the controller's library and graveyard ("search your library and graveyard for ..."). */
    public IntuitionEffect andGraveyard() {
        return new IntuitionEffect(count, filter, differentNames, upTo, true);
    }
}
