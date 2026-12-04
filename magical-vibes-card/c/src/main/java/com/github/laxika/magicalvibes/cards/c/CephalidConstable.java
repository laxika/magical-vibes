package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "10E", collectorNumber = "72")
@CardRegistration(set = "JUD", collectorNumber = "35")
public class CephalidConstable extends Card {

    public CephalidConstable() {
        targetUpTo(new EventValue(), new PermanentPredicateTargetFilter(
                new PermanentControlledByTriggeringPlayerPredicate(),
                "Target must be a permanent that player controls"), 1000)
                .addTrigger(Triggers.dealsCombatDamageToPlayer(), ReturnToHandEffect.target());
    }
}
