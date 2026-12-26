package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ELD", collectorNumber = "216")
public class ClockworkServant extends Card {

    public ClockworkServant() {
        for (ManaColor color : ManaColor.COLORS) {
            addTrigger(Triggers.enters(ObjectRelation.THIS),
                    TriggerOptions.DEFAULT.withInterveningIf(Conditions.spentToCastAtLeast(3, color)),
                    new DrawCardEffect(1));
        }
    }
}
