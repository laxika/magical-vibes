package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeDayAsEntersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MID", collectorNumber = "162")
@CardRegistration(set = "DBL", collectorNumber = "162")
public class SunstreakPhoenix extends Card {

    public SunstreakPhoenix() {
        addStaticEffect(new BecomeDayAsEntersEffect());
        addTrigger(new TriggerCondition(Triggers.dayBecomesNightOrNightBecomesDay(), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT,
                UnlessPaysEffect.youMayPay("{1}{R}", new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .enteringTapped())
                                .withPrompt("Pay {1}{R} to return Sunstreak Phoenix from your graveyard to the battlefield tapped?"));
    }
}
