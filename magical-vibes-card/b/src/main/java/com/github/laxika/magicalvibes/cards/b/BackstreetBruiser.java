package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCounterSum;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "SNC", collectorNumber = "35")
public class BackstreetBruiser extends Card {

    public BackstreetBruiser() {
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new PermanentCounterSum(
                        null, new PermanentIsCreaturePredicate(), CountScope.CONTROLLER), 2),
                new CanAttackAsThoughNoDefenderEffect()));
    }
}
