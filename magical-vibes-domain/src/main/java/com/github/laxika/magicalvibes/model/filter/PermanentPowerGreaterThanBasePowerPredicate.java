package com.github.laxika.magicalvibes.model.filter;

/** Matches permanents whose effective power is greater than their current base power. */
public record PermanentPowerGreaterThanBasePowerPredicate() implements PermanentPowerToughnessPredicate {
}
