package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * "Discard any number of [land] cards", "discard up to two cards": the controller chooses how many of the matching
 * cards in their hand to discard (0 through {@code max} and the number they have), then which ones, or with
 * {@code random} only how many, the cards then discarded at random. A {@code StepKind.DISCARD} step: "then draw that
 * many cards", "for each card discarded this way", "when you do" read it ({@code AmountThisWay(StepKind.DISCARD)},
 * {@code HappenedThisWay(StepKind.DISCARD)}). The number is chosen by a rerun before any change, and the discard
 * prompt adds each card to the step as it is answered. The chosen number is also the entry's event value.
 *
 * @param random          the cards are discarded at random, only their number chosen; needs no {@code filter}
 * @param filter          only hand cards matching it may be discarded; {@code null} for any card
 * @param max             at most this many; {@link #ANY_NUMBER} for no limit
 * @param cardDescription what the prompts call the cards ("cards", "land cards")
 */
public record DiscardAnyNumberEffect(boolean random, CardPredicate filter, int max, String cardDescription)
        implements CardEffect {

    /** {@link #max} of "any number". */
    public static final int ANY_NUMBER = Integer.MAX_VALUE;

    public DiscardAnyNumberEffect {
        Objects.requireNonNull(cardDescription, "cardDescription");
        if (max < 1) {
            throw new IllegalArgumentException("A discard of up to " + max + " cards discards nothing");
        }
        if (random && filter != null) {
            throw new IllegalArgumentException("A random discard can't be limited to matching cards");
        }
    }

    /** "Discard any number of cards", the cards discarded at random when {@code random}. */
    public DiscardAnyNumberEffect(boolean random) {
        this(random, null, ANY_NUMBER, "cards");
    }

    /** "Discard any number of cards". */
    public DiscardAnyNumberEffect() {
        this(false);
    }

    /** "Discard up to {@code max} cards". */
    public static DiscardAnyNumberEffect upTo(int max) {
        return new DiscardAnyNumberEffect(false, null, max, "cards");
    }

    /** "Discard any number of land cards": of the hand cards matching {@code filter}, called {@code cardDescription}. */
    public static DiscardAnyNumberEffect matching(CardPredicate filter, String cardDescription) {
        return new DiscardAnyNumberEffect(false, Objects.requireNonNull(filter, "filter"), ANY_NUMBER,
                cardDescription);
    }
}
