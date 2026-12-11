package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a card that shares a color with the spell being cast: "discard a card that shares a color with that spell"
 * (Dream Halls). The spell is known only where the cost is offered for it, so that reader binds the predicate to the
 * spell's colors ({@code PredicateEvaluationService.bindSpellColors}); unbound it matches nothing, and bound to a
 * colorless spell it matches nothing, as a colorless object has no color (CR 105.2c).
 */
public record CardSharesColorWithSpellPredicate() implements CardPredicate {
}
