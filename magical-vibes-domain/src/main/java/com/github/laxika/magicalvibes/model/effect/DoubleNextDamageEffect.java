package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "The next time {@code source} would deal damage this turn, it deals double that damage instead." A replacement, not a
 * prevention, so it also applies to damage that can't be prevented.
 *
 * @param source     what deals the damage, found as this resolves
 * @param combatOnly whether only its next combat damage is doubled
 */
public record DoubleNextDamageEffect(PermanentSubject source, boolean combatOnly) implements CardEffect, DoublingEffect {

    public DoubleNextDamageEffect {
        Objects.requireNonNull(source, "source");
    }

    @Override
    public boolean isDoublingEffect() {
        return true;
    }
}
