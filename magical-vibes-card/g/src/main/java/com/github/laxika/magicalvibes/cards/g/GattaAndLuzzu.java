package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIC", collectorNumber = "19")
@CardRegistration(set = "FIC", collectorNumber = "134")
public class GattaAndLuzzu extends Card {

    public GattaAndLuzzu() {
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        PreventDamageEffect.allToTargetCreatures()
                                .andThen(PreventionRider.forEachRecipient(
                                        new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE, new EventValue()))
                                        .countingUnpreventable()));
    }
}
