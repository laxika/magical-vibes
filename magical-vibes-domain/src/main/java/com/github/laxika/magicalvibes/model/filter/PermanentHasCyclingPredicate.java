package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a face-up permanent whose current card has a cycling ability (see {@link CardHasCyclingPredicate}) that no
 * effect removed (CR 613.1f), read for a permanent that left the battlefield as it last existed there.
 */
public record PermanentHasCyclingPredicate() implements PermanentCharacteristicPredicate {
}
