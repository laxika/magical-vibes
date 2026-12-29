package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OTJ", collectorNumber = "132")
public class LonghornSharpshooter extends Card {

    public LonghornSharpshooter() {
        addCastingOption(new AlternateHandCast("{3}{R}"));
        addTrigger(Triggers.becomesPlotted(), DealDamageEffect.toAnyTarget(2));
    }
}
