package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a spell whose mana value, power or toughness, as it is on the stack, equals the number chosen
 * on the evaluating source permanent.
 */
public record StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate()
        implements StackEntryPredicate {
}
