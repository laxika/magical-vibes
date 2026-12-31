package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;


@CardRegistration(set = "WAR", collectorNumber = "89")
public class TheElderspell extends Card {

    public TheElderspell() {
        target(new PermanentPredicateTargetFilter(
                new PermanentIsPlaneswalkerPredicate(),
                "Target must be a planeswalker"
        ), 0, 99).addSpellEffect(DestroyTargetPermanentEffect.eachTarget());

        addSpellEffect(PutCountersEffect.onOneYouControl(CounterType.LOYALTY,
                new Scaled(new AmountThisWay(StepKind.DESTROY), 2),
                new PermanentIsPlaneswalkerPredicate(), "a planeswalker you control"));
    }
}
