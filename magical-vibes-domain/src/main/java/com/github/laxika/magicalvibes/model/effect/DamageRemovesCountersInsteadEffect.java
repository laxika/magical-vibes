package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

/**
 * "If this would be dealt damage, remove that many {@code counterType} counters from it instead" (Vuzzle Spaceship). A
 * replacement effect: none of the damage is dealt, however few counters there are, and damage that can't be prevented is
 * replaced too.
 */
public record DamageRemovesCountersInsteadEffect(CounterType counterType) implements CardEffect {
}
