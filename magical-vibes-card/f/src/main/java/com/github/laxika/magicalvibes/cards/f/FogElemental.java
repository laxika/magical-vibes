package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "85")
@CardRegistration(set = "6ED", collectorNumber = "69")
@CardRegistration(set = "WTH", collectorNumber = "40")
@CardRegistration(set = "BTD", collectorNumber = "7")
public class FogElemental extends Card {

    public FogElemental() {
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE,
                RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endOfCombat(),
                        SacrificeSelfEffect.ofTriggeringPermanent()));
    }
}
