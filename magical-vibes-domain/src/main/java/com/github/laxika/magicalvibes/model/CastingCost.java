package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

/**
 * A cost among a casting option's {@link CastingOption#costs} that the cast pays itself and no cost handler does.
 */
public sealed interface CastingCost extends CostEffect permits DiscardCardCastingCost,
        DiscardXCardsCastingCost,
        SacrificePermanentsCost,
        SacrificeXPermanentsCastingCost,
        TapUntappedPermanentsCost, ReturnPermanentsCost, ExileCardsFromHandCastingCost,
        ExileTopCardsFromGraveyardCastingCost, ExileCardFromGraveyardCastingCost,
        ExileXCardsFromGraveyardCastingCost, ExileNCardsFromGraveyardCastingCost,
        ExilePermanentCastingCost,
        EachOpponentGainsLifeCastingCost,
        RevealCardsFromHandCastingCost, RemoveCountersFromControlledCreaturesCastingCost,
        RemoveXCountersFromControlledPermanentsCastingCost {
}
