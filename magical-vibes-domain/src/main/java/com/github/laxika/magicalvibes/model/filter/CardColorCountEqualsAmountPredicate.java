package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * Matches a card that's exactly {@code amount} colors, evaluated as the effect reading it resolves: "a creature card
 * that's exactly that many colors plus one" (Evolving Door, {@code SacrificedPermanentColorCount} plus
 * {@code Fixed(1)}). The resolving handler binds it with {@code AmountEvaluationService.bindAmounts}; unbound it matches
 * nothing.
 */
public record CardColorCountEqualsAmountPredicate(DynamicAmount amount) implements CardPredicate {

    public CardColorCountEqualsAmountPredicate {
        Objects.requireNonNull(amount, "amount");
    }
}
