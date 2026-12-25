package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "136")
public class BrazenBlademaster extends Card {

    public BrazenBlademaster() {
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.controlsAtLeast(2, new PermanentIsArtifactPredicate())),
                        BoostEffect.self(2, 1));
    }
}
