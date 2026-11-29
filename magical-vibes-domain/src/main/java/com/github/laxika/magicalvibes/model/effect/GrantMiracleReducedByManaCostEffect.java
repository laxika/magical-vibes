package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/** Static effect that grants matching cards in hand miracle for their mana cost reduced by a fixed generic amount. */
public record GrantMiracleReducedByManaCostEffect(CardPredicate filter, int genericReduction)
        implements MiracleGrantingEffect {

    @Override
    public CardPredicate miracleGrantFilter() {
        return filter;
    }

    @Override
    public String miracleCostFor(GameData gameData, Card card) {
        String manaCost = card == null ? null : gameData.baseManaCostOf(card);
        if (manaCost == null || manaCost.isBlank()) {
            return null;
        }
        return new ManaCost(manaCost)
                .reducedBy(new ManaCost("{" + genericReduction + "}"))
                .toManaCostString();
    }
    @Override
    public int miracleXReductionFor(GameData gameData, Card card) {
        String manaCost = card == null ? null : gameData.baseManaCostOf(card);
        return manaCost == null ? 0 : Math.max(0, genericReduction - new ManaCost(manaCost).getGenericCost());
    }
}
