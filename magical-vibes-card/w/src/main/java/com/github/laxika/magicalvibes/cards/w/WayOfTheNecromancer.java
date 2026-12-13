package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "239")
public class WayOfTheNecromancer extends Card {

    public WayOfTheNecromancer() {
        // When this enters, empower Jace 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(2));

        // Whenever a creature you control dies, put a loyalty counter on each planeswalker you control.
        addTrigger(Triggers.creatureDies(ObjectRelation.YOU_CONTROL),
                PutCountersEffect.onEachYouControl(CounterType.LOYALTY, 1, new PermanentIsPlaneswalkerPredicate()));
    }
}
