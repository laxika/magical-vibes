package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "THB", collectorNumber = "178")
@CardRegistration(set = "THB", collectorNumber = "327")
public class MantleOfTheWolf extends Card {

    public MantleOfTheWolf() {
        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(4, 4, Subjects.attachedCreature()))
                .addTrigger(Triggers.putIntoGraveyardFrom(Zone.BATTLEFIELD, ObjectRelation.THIS),
                        CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN, CardSubtype.WOLF).withAmount(2));
    }
}
