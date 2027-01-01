package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "INR", collectorNumber = "228")
@CardRegistration(set = "SOI", collectorNumber = "241")
@CardRegistration(set = "SIR", collectorNumber = "228")
@CardRegistration(set = "FIC", collectorNumber = "317")
@CardRegistration(set = "SOC", collectorNumber = "292")
public class AlteredEgo extends Card {

    public AlteredEgo() {
        // This spell can't be countered.
        addStaticEffect(new CantBeCounteredEffect());
        // You may have this creature enter as a copy of any creature on the battlefield,
        // except it enters with X additional +1/+1 counters on it.
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
    }
}
