package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.Arrays;
import java.util.List;

/**
 * "Search your library and graveyard for [a card of each description], reveal those cards, put them into your hand,
 * then shuffle": up to one card matching each of {@code cards}, in that order. Both zones are searched (an "and"
 * search asks no zones, unlike an "and/or" one), the library once for all the descriptions (CR 701.23h), whatever is
 * found. A description matched only in the graveyard, a public zone, is taken from it; one matched in the library is a
 * pick that also offers the graveyard's matches and can find nothing only when the graveyard has none (CR 701.23b).
 * "Then shuffle" shuffles even a library that couldn't be searched (the Leonin Arbiter ruling).
 *
 * @param cards                   the descriptions searched for, one card each
 * @param continuesPreviousSearch whether this is a later part of a search an earlier effect of the same spell or
 *                                ability began ("search your library for X. Search your library and graveyard for Y,
 *                                ..., then shuffle" is one library search, CR 701.23h): the library is searched on
 *                                without being recorded as a new search
 */
public record SearchLibraryAndGraveyardForCardsToHandEffect(List<CardPredicate> cards, boolean continuesPreviousSearch)
        implements CardEffect {

    public SearchLibraryAndGraveyardForCardsToHandEffect {
        cards = List.copyOf(cards);
        if (cards.isEmpty()) {
            throw new IllegalArgumentException("A search looks for at least one card");
        }
    }

    /** A search of its own: the library search is recorded as it begins. */
    public SearchLibraryAndGraveyardForCardsToHandEffect(List<CardPredicate> cards) {
        this(cards, false);
    }

    /** The same search as the later part of a library search an earlier effect began (CR 701.23h). */
    public SearchLibraryAndGraveyardForCardsToHandEffect asContinuationOfPreviousSearch() {
        return new SearchLibraryAndGraveyardForCardsToHandEffect(cards, true);
    }

    /** "Search your library and graveyard for a card named A, a card named B, ...". */
    public static SearchLibraryAndGraveyardForCardsToHandEffect named(String... cardNames) {
        return new SearchLibraryAndGraveyardForCardsToHandEffect(Arrays.stream(cardNames)
                .<CardPredicate>map(CardNamedPredicate::new).toList());
    }
}
