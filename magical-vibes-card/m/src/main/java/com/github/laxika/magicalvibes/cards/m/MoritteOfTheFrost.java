package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect.When;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;


@CardRegistration(set = "KHM", collectorNumber = "223")
@CardRegistration(set = "KHM", collectorNumber = "328")
public class MoritteOfTheFrost extends Card {

    public MoritteOfTheFrost() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentControlledBySourceControllerPredicate(),
                        "permanent you control")
                .except(CopyExceptions.NONE.alsoWithSupertypes(CardSupertype.LEGENDARY, CardSupertype.SNOW))
                .exceptWhen(When.COPY_IS_CREATURE, CopyExceptions.withKeywords(Keyword.CHANGELING))
                .withCountersWhen(When.COPY_IS_CREATURE, CounterType.PLUS_ONE_PLUS_ONE, 2));
    }
}
