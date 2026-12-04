package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate;

@CardRegistration(set = "BNG", collectorNumber = "42")
public class KrakenOfTheStraits extends Card {

    public KrakenOfTheStraits() {
        // Creatures with power less than the number of Islands you control can't block this creature.
        addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(PermanentStatAmountPredicate.lessThan(
                PermanentStatAmountPredicate.Stat.POWER,
                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.ISLAND), CountScope.CONTROLLER))));
    }
}
