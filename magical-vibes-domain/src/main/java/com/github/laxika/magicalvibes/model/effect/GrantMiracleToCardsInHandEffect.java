package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MiracleCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/** Static effect that grants the given miracle cost to matching cards in the controller's hand. */
public record GrantMiracleToCardsInHandEffect(CardPredicate filter, String miracleCost)
        implements MiracleGrantingEffect {

    @Override
    public CardPredicate miracleGrantFilter() {
        return filter;
    }

    @Override
    public MiracleCost miracleCostFor(GameData gameData, Card card) {
        return new MiracleCost(miracleCost);
    }
}
