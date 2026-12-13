package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "208")
public class WayOfTheMentor extends Card {

    public WayOfTheMentor() {
        // When Way of the Mentor enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Whenever you gain life, put a loyalty counter on each planeswalker you control.
        addTrigger(Triggers.youGainLife(),
                PutCountersEffect.onEachYouControl(CounterType.LOYALTY, 1, new PermanentIsPlaneswalkerPredicate()));
    }
}
