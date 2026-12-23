package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "145")
@CardRegistration(set = "WOE", collectorNumber = "350")
public class RealmScorcherHellkite extends Card {

    public RealmScorcherHellkite() {
        addStaticEffect(KickerEffect.bargain());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new Kicked()),
                new AwardAnyColorManaEffect(4, true));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(DealDamageEffect.toAnyTarget(1)),
                "{1}{R}: This creature deals 1 damage to any target."
        ));
    }
}
