package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Cost that puts one card an opponent owns from exile into that player's graveyard.
 */
public record PutOpponentOwnedExiledCardIntoGraveyardCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
