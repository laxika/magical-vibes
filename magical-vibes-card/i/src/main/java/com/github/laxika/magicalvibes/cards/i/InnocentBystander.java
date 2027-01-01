package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "133")
public class InnocentBystander extends Card {

    public InnocentBystander() {
        addTrigger(Triggers.dealtDamage(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.eventValueAtLeast(3)),
                CreateTokenEffect.investigate(1));
    }
}
