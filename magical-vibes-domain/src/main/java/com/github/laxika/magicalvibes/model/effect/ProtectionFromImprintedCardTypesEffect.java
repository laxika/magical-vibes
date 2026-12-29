package com.github.laxika.magicalvibes.model.effect;

import java.util.Set;

/**
 * Static self effect that grants protection from each card type of the card imprinted on the
 * source permanent.
 */
public record ProtectionFromImprintedCardTypesEffect() implements CardEffect {
    @Override
    public Set<Class<? extends CardEffect>> grantedStaticEffectTypes() {
        return Set.of(ProtectionFromCardTypesEffect.class);
    }
}
