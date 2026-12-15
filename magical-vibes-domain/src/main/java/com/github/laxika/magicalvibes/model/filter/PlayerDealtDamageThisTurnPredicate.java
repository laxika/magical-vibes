package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches players that have been dealt damage this turn (from any source — combat, spells, abilities).
 * Evaluated against the turn's damage history ({@code DamageHistory}).
 */
public record PlayerDealtDamageThisTurnPredicate() implements PlayerPredicate {
}
