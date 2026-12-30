package com.github.laxika.magicalvibes.model.effect;

import java.util.Set;

/**
 * STATIC: the source's controller and creatures they control have protection from the card type
 * chosen for the source permanent. Pair with {@link ChooseCardTypeOnEnterEffect} for the choice.
 */
public record GrantProtectionFromChosenCardTypeToControllerAndOwnCreaturesEffect() implements CardEffect {
    @Override
    public Set<Class<? extends CardEffect>> grantedStaticEffectTypes() {
        return Set.of(ProtectionFromCardTypesEffect.class);
    }
}
