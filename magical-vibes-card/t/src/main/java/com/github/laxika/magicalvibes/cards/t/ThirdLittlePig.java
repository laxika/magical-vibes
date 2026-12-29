package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YWOE", collectorNumber = "28")
public class ThirdLittlePig extends Card {

    public ThirdLittlePig() {
        addTrigger(Triggers.youConjure(), PerpetuallyBoostCardEffect.toThisCard(1, 1));
        addTrigger(new TriggerCondition(Triggers.youConjure(), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT, PerpetuallyBoostCardEffect.toThisCard(1, 1));
    }
}
