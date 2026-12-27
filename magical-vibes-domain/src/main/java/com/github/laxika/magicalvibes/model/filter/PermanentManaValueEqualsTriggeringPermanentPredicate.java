package com.github.laxika.magicalvibes.model.filter;

/** Matches permanents whose mana value equals the mana value of the triggering permanent. */
public record PermanentManaValueEqualsTriggeringPermanentPredicate() implements PermanentManaValuePredicate {
}
