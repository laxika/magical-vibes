package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches players who declared at least one attacker this turn.
 * Read from the turn's declarations of attackers ({@code AttackHistory.attacked}).
 */
public record PlayerAttackedThisTurnPredicate() implements PlayerPredicate {
}
