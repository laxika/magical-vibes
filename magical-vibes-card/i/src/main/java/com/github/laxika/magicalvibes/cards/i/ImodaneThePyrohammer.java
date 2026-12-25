package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WOE", collectorNumber = "137")
@CardRegistration(set = "WOE", collectorNumber = "348")
public class ImodaneThePyrohammer extends Card {

    public ImodaneThePyrohammer() {
        addTrigger(Triggers.instantOrSorceryYouControlDealsDamage()
                        .to(new Recipient(ObjectRelation.ANY, Triggers.CREATURE, null, null, true)),
                DealDamageEffect.to(Subjects.eachOpponent(), new EventValue()));
    }
}
