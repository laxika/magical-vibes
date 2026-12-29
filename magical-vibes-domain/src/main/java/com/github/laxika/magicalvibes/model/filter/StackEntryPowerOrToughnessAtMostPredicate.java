package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a spell whose power or toughness, as it is on the stack, is at most a fixed number.
 */
public record StackEntryPowerOrToughnessAtMostPredicate(int maxValue)
        implements StackEntryPredicate {
}
