package com.github.laxika.magicalvibes.model.effect;

/**
 * Adds one mana of the color an earlier {@link ChooseColorAtResolutionEffect} step of the resolution chose.
 */
public record AwardManaOfChosenColorEffect() implements ManaProducingEffect {
}
