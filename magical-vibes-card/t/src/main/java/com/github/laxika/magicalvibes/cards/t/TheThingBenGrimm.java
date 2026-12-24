package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSH", collectorNumber = "190")
public class TheThingBenGrimm extends Card {

    public TheThingBenGrimm() {
        addTrigger(Triggers.oneOrMoreSourcesYouControlDealDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.HERO))
                        .withDamageSourceSpellFilter(new CardSubtypePredicate(CardSubtype.HERO)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2));
    }
}
