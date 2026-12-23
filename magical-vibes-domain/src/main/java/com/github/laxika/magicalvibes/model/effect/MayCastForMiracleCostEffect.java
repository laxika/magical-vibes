package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.MiracleCost;

/** Marker for the resolution-time "you may cast this for its miracle cost" choice, for {@code cost}. */
public record MayCastForMiracleCostEffect(MiracleCost cost) implements CardEffect {
}
