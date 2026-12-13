package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "199")
public class KothOfTheHomestead extends Card {

    public KothOfTheHomestead() {
        // Landfall — Whenever a land you control enters, you gain 1 life.
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), new GainLifeEffect(1));

        // Whenever a Plains you control enters, put a +1/+1 counter on target creature.
        target(TargetFilters.creature()).addTrigger(
                Triggers.enters(new PermanentHasSubtypePredicate(CardSubtype.PLAINS), ObjectRelation.YOU_CONTROL),
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
    }
}
