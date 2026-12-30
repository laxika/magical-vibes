package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Untap N tapped permanents matching {@code filter} as a cost. With {@code opponentControlled} the
 * choices come from opponents' battlefields instead of the activating player's ("Untap a tapped land
 * an opponent controls", Benthic Explorers); a single-permanent instance keeps the untapped permanent
 * on the activation, so {@link AwardManaOfTypeLandsCouldProduceEffect} over
 * {@link ManaColorLandScope#UNTAPPED_FOR_COST} can read it.
 */
public record UntapMultiplePermanentsCost(int count, PermanentPredicate filter, boolean excludeSource,
                                          boolean opponentControlled) implements CostEffect {

    /** A single untapped permanent is kept on the activation ("that land", Benthic Explorers). */
    @Override
    public boolean tracksChosenPermanents() {
        return count == 1;
    }

    public UntapMultiplePermanentsCost(int count, PermanentPredicate filter) {
        this(count, filter, false, false);
    }

    public UntapMultiplePermanentsCost(int count, PermanentPredicate filter, boolean excludeSource) {
        this(count, filter, excludeSource, false);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
