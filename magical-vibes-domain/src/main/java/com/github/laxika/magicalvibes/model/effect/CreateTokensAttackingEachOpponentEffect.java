package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

/**
 * Creates the wrapped token count for each opponent, with each token attacking that opponent.
 *
 * @param orTheirPlaneswalkers whether each token attacks that opponent or a planeswalker they control instead, its
 *                             controller choosing (Adeline, Resplendent Cathar)
 */
public record CreateTokensAttackingEachOpponentEffect(CreateTokenEffect token, boolean orTheirPlaneswalkers)
        implements TokenCreatingEffect {

    /** Each token attacks its opponent. */
    public CreateTokensAttackingEachOpponentEffect(CreateTokenEffect token) {
        this(token, false);
    }

    /** "Tapped and attacking that player or a planeswalker they control". */
    public static CreateTokensAttackingEachOpponentEffect orTheirPlaneswalkers(CreateTokenEffect token) {
        return new CreateTokensAttackingEachOpponentEffect(token, true);
    }

    @Override
    public DynamicAmount tokenAmount() {
        return token.amount();
    }

    @Override
    public CardType tokenType() {
        return token.profile().type();
    }

    @Override
    public int tokenPower() {
        return token.tokenPower();
    }

    @Override
    public int tokenToughness() {
        return token.tokenToughness();
    }
}
