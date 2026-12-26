package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AirbendTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLA", collectorNumber = "6")
public class AirbenderAscension extends Card {

    public AirbenderAscension() {
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), AirbendTargetPermanentEffect.targeting(TargetPredicates.creature()));

        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL),
                PutCountersEffect.onSelf(CounterType.QUEST));

        target(TargetFilters.creatureYouControl(), 0, 1)
                .addTrigger(Triggers.endStep(ActivePlayer.YOU),
                        TriggerOptions.DEFAULT.withInterveningIf(
                                Conditions.countersOnSourceAtLeast(4, CounterType.QUEST)),
                        FlickerEffect.flickerTarget());
    }
}
