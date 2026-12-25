package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentToughnessEqualsEventValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "234")
public class TaiiWakeenPerfectShot extends Card {

    public TaiiWakeenPerfectShot() {
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL)
                        .to(Recipient.permanent(ObjectRelation.ANY, Triggers.CREATURE)).withNoncombatDamageOnly(),
                TriggerOptions.DEFAULT.withEventCondition(new TriggeringPermanentToughnessEqualsEventValue()),
                new DrawCardEffect(1));
        addActivatedAbility(new ActivatedAbility(true, "{X}",
                List.of(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(new XValue(), true)
                                .toAnyPermanentOrPlayer())),
                "{X}, {T}: If a source you control would deal noncombat damage to a permanent or player this turn, it deals that much damage plus X instead."));
    }
}
