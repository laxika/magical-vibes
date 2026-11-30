package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.UUID;

/**
 * Adds mana of one type that a land in the selected scope could produce. The amount is chosen
 * after the type is chosen, so an amount greater than one produces that many mana of the same
 * type rather than prompting independently for each mana.
 *
 * @param untappedLandId the land untapped to pay this activation's cost, for {@code UNTAPPED_FOR_COST} ("that
 *                       land", Benthic Explorers); {@code null} in the card definition, filled in as the ability is
 *                       activated
 */
public record AwardManaOfTypeLandsCouldProduceEffect(ManaColorLandScope scope,
                                                     PermanentPredicate landPredicate,
                                                     DynamicAmount amount,
                                                     UUID untappedLandId)
        implements ManaProducingEffect {

    public AwardManaOfTypeLandsCouldProduceEffect(ManaColorLandScope scope,
                                                   PermanentPredicate landPredicate) {
        this(scope, landPredicate, new Fixed(1));
    }

    public AwardManaOfTypeLandsCouldProduceEffect(ManaColorLandScope scope,
                                                   PermanentPredicate landPredicate,
                                                   DynamicAmount amount) {
        this(scope, landPredicate, amount, null);
    }

    /** This effect for one activation whose cost untapped {@code landId}. */
    public AwardManaOfTypeLandsCouldProduceEffect withUntappedLand(UUID landId) {
        return new AwardManaOfTypeLandsCouldProduceEffect(scope, landPredicate, amount, landId);
    }
}
