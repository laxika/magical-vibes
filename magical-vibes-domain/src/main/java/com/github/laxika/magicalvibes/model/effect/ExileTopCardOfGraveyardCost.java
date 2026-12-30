package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Cost effect that requires exiling the top card of the payer's graveyard, or its top {@code count} cards: the cards
 * most recently put there, i.e. the last elements of the append-ordered graveyard list. There is no choice involved;
 * with too few matching cards the cost can't be paid.
 *
 * <p>{@code requiredType} and {@code predicate} narrow it to "the top [matching] cards of your graveyard": the matching
 * cards closest to the top, with nonmatching cards above them skipped rather than blocking. {@code null} means any card.
 *
 * <p>Used by Alms ({@code {1}}, Exile the top card of your graveyard) as an activation cost, by Barrow Ghoul
 * ({@code CREATURE}) as the payable side of a {@code UnlessPaysEffect} and by Spinning Darkness (three black cards) as
 * an alternative cost.
 */
public record ExileTopCardOfGraveyardCost(CardType requiredType, CardPredicate predicate, int count)
        implements CostEffect, GraveyardOrderReader {

    public ExileTopCardOfGraveyardCost {
        if (count < 1) {
            throw new IllegalArgumentException("exile count must be >= 1");
        }
    }

    /** "Exile the top card of your graveyard" — no type restriction. */
    public ExileTopCardOfGraveyardCost() {
        this(null);
    }

    /** "Exile the top [type] card of your graveyard". */
    public ExileTopCardOfGraveyardCost(CardType requiredType) {
        this(requiredType, null, 1);
    }

    /** With a required type, only the order of that type's cards counts: the others are skipped. */
    @Override
    public CardType graveyardOrderType() {
        return requiredType;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
