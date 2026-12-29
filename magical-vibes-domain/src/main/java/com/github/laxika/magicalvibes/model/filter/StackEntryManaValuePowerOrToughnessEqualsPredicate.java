package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a spell whose mana value, power or toughness, as it is on the stack, equals a fixed number.
 */
public record StackEntryManaValuePowerOrToughnessEqualsPredicate(int number)
        implements StackEntryPredicate {
}
