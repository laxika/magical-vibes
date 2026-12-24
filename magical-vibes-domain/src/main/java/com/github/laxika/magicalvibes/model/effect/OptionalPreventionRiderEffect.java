package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PendingPreventionRider;

/**
 * "If damage is prevented this way, you may ...": the choice about {@code pending}, offered once the damage is prevented
 * and done as part of the prevention, without a stack object (CR 615.5).
 */
public record OptionalPreventionRiderEffect(PendingPreventionRider pending) implements CardEffect {
}
