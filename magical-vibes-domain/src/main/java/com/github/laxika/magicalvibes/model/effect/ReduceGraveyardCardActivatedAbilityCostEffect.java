package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Reduces the activation cost of activated abilities of cards matching {@code filter} in the
 * controller's graveyard by {@code amount} generic mana (static, controller-scoped). E.g. Embalmer's
 * Tools with a creature-card predicate and amount 1; with {@code preventsReductionBelowOneMana} the reduction leaves at
 * least one mana in the cost (Convergence of Dominion).
 */
public record ReduceGraveyardCardActivatedAbilityCostEffect(CardPredicate filter, int amount,
                                                           boolean preventsReductionBelowOneMana)
        implements GraveyardActivatedAbilityCostReducingEffect {

    public ReduceGraveyardCardActivatedAbilityCostEffect(CardPredicate filter, int amount) {
        this(filter, amount, false);
    }

    @Override
    public CardPredicate affectedGraveyardCards() {
        return filter;
    }

    @Override
    public int genericCostReduction() {
        return amount;
    }
}
