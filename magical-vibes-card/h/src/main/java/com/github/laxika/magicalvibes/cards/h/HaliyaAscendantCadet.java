package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EOE", collectorNumber = "218")
public class HaliyaAscendantCadet extends Card {

    public HaliyaAscendantCadet() {
        PutCountersEffect counter =
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1);

        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.enters(ObjectRelation.THIS), counter)
                .addTrigger(Triggers.attacks(), counter);

        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)),
                new DrawCardEffect(1));
    }
}
