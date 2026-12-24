package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.UUID;

/**
 * The delayed triggered ability of a {@link PreventionRider} that waits for the next end step (Sacred Boon): resolves
 * {@code effects} with their event value the damage the prevention effect in force as {@code preventionId} has prevented
 * by then, also what it prevented in response to this ability. Does nothing if it prevented none.
 */
public record ForPreventedDamageEffect(UUID preventionId, List<CardEffect> effects) implements CardEffect {

    public ForPreventedDamageEffect {
        effects = List.copyOf(effects);
    }
}
