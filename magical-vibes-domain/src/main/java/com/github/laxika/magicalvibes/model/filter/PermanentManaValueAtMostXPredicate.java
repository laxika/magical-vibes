package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents whose mana value is at most X, where X comes from the {@link FilterContext#xValue()} at
 * evaluation time; while X isn't known yet every permanent matches. Used for effects like "Destroy each nonland
 * permanent with mana value X or less" (Gaze of Granite); the {@code or less} sibling of
 * {@link PermanentManaValueEqualsXPredicate}.
 */
public record PermanentManaValueAtMostXPredicate() implements PermanentManaValuePredicate {
}
