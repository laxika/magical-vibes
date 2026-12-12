package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Static marker allowing loyalty abilities to be activated on any player's turn any time the
 * activating player could cast an instant. On a planeswalker it applies to that planeswalker; on
 * an emblem, or floated on a player with {@link GrantStaticEffectToPlayerEffect}, it applies to
 * planeswalkers controlled by that player that match {@code filter} (Jace's Machinations: "until
 * end of turn, you may activate loyalty abilities of Jace planeswalkers you control …").
 *
 * @param filter the planeswalkers it covers; {@code null} for every planeswalker
 */
public record AllowLoyaltyActivationAtInstantSpeedEffect(PermanentPredicate filter) implements CardEffect {

    /** Covers every planeswalker. */
    public AllowLoyaltyActivationAtInstantSpeedEffect() {
        this(null);
    }
}
