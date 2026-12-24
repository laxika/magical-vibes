package com.github.laxika.magicalvibes.model.effect;

/** Adds two equal-sized batches of mana, each in a different chosen color, to be spent as {@code restriction} says. */
public record AwardTwoDifferentColorManaEffect(int amount, ManaRestriction restriction)
        implements ManaProducingEffect {
}
