package com.github.laxika.magicalvibes.model.amount;

/**
 * The total life gained this turn, summed over the players in scope, read from the turn history
 * ({@code LifeHistory}). Used by Voracious Wurm ("enters with X +1/+1 counters, where X is the amount
 * of life you've gained this turn" — {@link CountScope#CONTROLLER}).
 */
public record LifeGainedThisTurn(CountScope scope) implements DynamicAmount {
}
