package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[It] loses '[static ability]'" (Glittering Lion), "loses all '[static ability]' abilities" (Tolaria, Shelkin
 * Brownie): the permanent a resolution floats this on ({@link ApplyRuleToPermanentEffect}) loses its static abilities
 * of {@code effectType}, a layer-6 ability removal (CR 613.1f). The abilities of that kind it has as the effect begins
 * are removed; one granted later is newer and stays (CR 613.7).
 *
 * @param effectType the concrete static effect type to remove
 */
public record LosesStaticAbilitiesEffect(Class<? extends CardEffect> effectType) implements CardEffect {

    public LosesStaticAbilitiesEffect {
        Objects.requireNonNull(effectType, "effectType");
    }
}
