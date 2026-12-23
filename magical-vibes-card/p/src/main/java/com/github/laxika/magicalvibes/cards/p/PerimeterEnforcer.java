package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "31")
public class PerimeterEnforcer extends Card {

    public PerimeterEnforcer() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.DETECTIVE),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                BoostEffect.self(1, 1));

        addTrigger(Triggers.turnedFaceUp(
                        new PermanentHasSubtypePredicate(CardSubtype.DETECTIVE),
                        ObjectRelation.YOU_CONTROL),
                BoostEffect.self(1, 1));
    }
}
