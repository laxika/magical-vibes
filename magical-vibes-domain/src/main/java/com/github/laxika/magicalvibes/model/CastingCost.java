package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

/**
 * A cost among a casting option's {@link CastingOption#costs} that the cast pays itself and no cost handler does.
 */
public sealed interface CastingCost extends CostEffect permits DiscardCardCastingCost,
        DiscardXCardsCastingCost,
        ExileCardsFromHandCastingCost,
        ExileTopCardsFromGraveyardCastingCost, ExileCardFromGraveyardCastingCost,
        ExileXCardsFromGraveyardCastingCost, ExileNCardsFromGraveyardCastingCost,
        EachOpponentGainsLifeCastingCost,
        RevealCardsFromHandCastingCost, RemoveCountersFromControlledCreaturesCastingCost,
        RemoveXCountersFromControlledPermanentsCastingCost {
}
