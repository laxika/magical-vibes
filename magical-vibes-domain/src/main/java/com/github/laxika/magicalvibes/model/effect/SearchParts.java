package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Objects;

/**
 * The parts of one library search that looks for several cards one after another, each part with its own description or
 * its own place for what it finds. It is one search (CR 701.23h): every card is found before any moves, and a card one
 * part found isn't found again by a later one.
 */
public sealed interface SearchParts {

    /**
     * "Put one onto the battlefield tapped and the other into your hand": the first {@code first} cards found go to the
     * search's destination, each further one to {@code others}. Whoever finds no more than {@code first} cards puts all of
     * them there ("if you choose to find only one basic land card, you put it onto the battlefield tapped", Cultivate's
     * ruling), so declining one of the first cards ends the search.
     */
    record FirstTo(int first, LibrarySearchDestination others) implements SearchParts {

        public FirstTo {
            if (first < 1) {
                throw new IllegalArgumentException("At least one card is found first: " + first);
            }
            Objects.requireNonNull(others, "others");
        }
    }

    /**
     * "A white card, a blue card, ...": after the search's own description one more card for each of {@code filters}. A
     * card that matches several is found for one of them.
     */
    record AndFor(List<CardPredicate> filters) implements SearchParts {

        public AndFor {
            filters = List.copyOf(filters);
        }
    }

    /**
     * "For each land destroyed this way, its controller [may] search their library for a basic land card": the search's
     * count is a number of picks of one card, each asked for by itself, and with "may" chosen by itself.
     */
    record OneForEach() implements SearchParts {
    }

    /**
     * "For each of those permanents, [you may] search your library for a card with the same name as that permanent": one
     * card the search's filter matches for each permanent named, none for one without a name (CR 708.2a).
     *
     * @param optional "you may search": a player who can't search can't choose to, so nothing is shuffled either (Leonin
     *                 Arbiter's ruling)
     */
    record SameNameAsEach(PermanentSubject permanents, boolean optional) implements SearchParts {

        public SameNameAsEach {
            Objects.requireNonNull(permanents, "permanents");
            if (permanents.declaresTarget()) {
                throw new IllegalArgumentException("The search for each permanent's name targets none: " + permanents);
            }
        }
    }
}
