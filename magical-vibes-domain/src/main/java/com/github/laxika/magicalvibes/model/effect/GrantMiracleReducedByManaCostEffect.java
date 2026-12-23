package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MiracleCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/** Static effect that grants matching cards in hand miracle for their mana cost reduced by a fixed generic amount. */
public record GrantMiracleReducedByManaCostEffect(CardPredicate filter, int genericReduction)
        implements MiracleGrantingEffect {

    @Override
    public CardPredicate miracleGrantFilter() {
        return filter;
    }

    @Override
    public MiracleCost miracleCostFor(GameData gameData, Card card) {
        return MiracleCost.reducedManaCostOf(gameData, card, genericReduction);
    }
}
