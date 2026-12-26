package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "155")
public class TheRollercrusherRide extends Card {

    public TheRollercrusherRide() {
        targetUpTo(new XValue(), TargetFilters.creature(), 100)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        DealDamageEffect.toEachTarget(new XValue()));
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new DoubleControllerDamageEffect(null, false)));
    }
}
