package com.github.laxika.magicalvibes.model.effect;

/**
 * Replacement effect (CR 614): "If [this creature] would die, instead exile it
 * with {@code count} egg counters on it."
 *
 * <p>Applies only to a move from the battlefield (i.e. "die"). The
 * card is exiled and its egg counters are tracked in
 * {@code GameData.exiledCardCounters} (kind {@code EGG}).</p>
 *
 * <p>Pair with upkeep-trigger handling in {@code StepTriggerService} which removes
 * one egg counter per upkeep and returns the card to the battlefield when the last
 * counter is removed.</p>
 */
public record ExileWithEggCountersInsteadOfDyingEffect(int count) implements CardEffect {
}
