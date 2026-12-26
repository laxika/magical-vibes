package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLB", collectorNumber = "107")
public class RottenmouthViper extends Card {

    public RottenmouthViper() {
        addStaticEffect(new SacrificeCreaturesForCostReductionEffect(
                1, new PermanentNotPredicate(new PermanentIsLandPredicate())));

        SequenceEffect blightTrigger = SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.BLIGHT),
                UnlessPaysEffect.eachOpponentLosesLifeUnlessTheySacrificeOrDiscard(4)
                        .repeated(new CountersOnSource(CounterType.BLIGHT)));
        addTrigger(Triggers.enters(ObjectRelation.THIS), blightTrigger);
        addTrigger(Triggers.attacks(), blightTrigger);
    }
}
