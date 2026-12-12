package com.github.laxika.magicalvibes.model.effect;

/**
 * Static marker: "Planeswalkers you control aren't put into their owners' graveyards for having 0 loyalty."
 * (Sanctum Lurker).
 * <p>
 * Read off the source's own active static effects in {@code StateBasedActionService}: while a permanent with this
 * ability is on its controller's battlefield, the CR 704.5i state-based action skips that player's planeswalkers.
 * Damage and loyalty costs still remove counters as usual. No layer handler — rules-modifying marker only.
 */
public record PlaneswalkersYouControlSurviveZeroLoyaltyEffect() implements CardEffect {
}
