package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EOE", collectorNumber = "181")
public class EusocialEngineering extends Card {

    public EusocialEngineering() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.colorlessCreature("Robot", 2, 2, CardSubtype.ROBOT).withTypes(CardType.ARTIFACT));
        addCastingOption(new AlternateHandCast("{1}{G}"));
    }
}
