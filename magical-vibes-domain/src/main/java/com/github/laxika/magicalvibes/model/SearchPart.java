package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Objects;

/**
 * A part of a search still to come ({@link LibrarySearchParams#laterParts()}): once the part before it is over, it is
 * offered in turn if it can still find a card.
 *
 * @param limits              which cards it finds, and which of them together with what the search already found
 * @param cards               the cards it could find as the search began
 * @param count               how many it finds at most
 * @param prompt              what the searcher is asked, without the number of cards still to find and the full stop
 * @param canFailToFind       whether the searcher may find none ({@code false} only for a search for a mere quantity,
 *                            CR 701.23d)
 * @param mayLeavePublicCards whether that holds for a matching card in a graveyard, a public zone, too: otherwise it has
 *                            to be found (CR 701.23b)
 * @param onlyAfterFullPart   whether it is offered only when the part before it found all its cards
 */
public record SearchPart(SearchLimits limits, List<Card> cards, int count, String prompt, boolean canFailToFind,
                         boolean mayLeavePublicCards,
                         boolean onlyAfterFullPart) {

    public SearchPart {
        Objects.requireNonNull(limits, "limits");
        cards = List.copyOf(cards);
    }
}
