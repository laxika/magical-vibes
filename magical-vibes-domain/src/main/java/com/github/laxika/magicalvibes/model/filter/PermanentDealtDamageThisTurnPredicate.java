package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that have been dealt damage this turn (from any source — combat, spells, abilities).
 * Evaluated against the turn's damage history ({@code DamageHistory}).
 */
public record PermanentDealtDamageThisTurnPredicate() implements PermanentHistoryPredicate {
}
