package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "52")
public class DarkMatterManipulator extends Card {

    public DarkMatterManipulator() {
        // When this creature enters, mill three cards.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MillEffect(3, Subjects.you()));

        // This creature gets +2/+0 for every seven cards in your graveyard.
        Scaled power = new Scaled(new Divided(new CardsInGraveyard(null, CountScope.CONTROLLER), 7), 2);
        addStaticEffect(new DynamicStaticBoostEffect(power, new Fixed(0), Subjects.source()));
    }
}
