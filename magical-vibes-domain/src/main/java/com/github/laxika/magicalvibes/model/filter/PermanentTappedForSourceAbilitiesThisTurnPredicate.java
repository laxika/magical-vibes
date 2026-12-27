package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a permanent that was tapped this turn to pay for an ability of the source permanent ("Merfolk tapped this
 * turn to pay for its abilities", Vodalian War Machine).
 * The source is the permanent on the battlefield, or as it last existed there for a "when this dies" ability.
 */
public record PermanentTappedForSourceAbilitiesThisTurnPredicate() implements PermanentHistoryPredicate {
}
