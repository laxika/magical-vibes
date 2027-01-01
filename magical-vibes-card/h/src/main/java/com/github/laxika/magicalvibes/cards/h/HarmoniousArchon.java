package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ELD", collectorNumber = "17")
@CardRegistration(set = "ELD", collectorNumber = "338")
@CardRegistration(set = "ONC", collectorNumber = "74")
public class HarmoniousArchon extends Card {

    public HarmoniousArchon() {
        addStaticEffect(new SetBasePowerToughnessEffect(3, 3,
                Subjects.allCreatures(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.ARCHON))));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN).withAmount(2));
    }
}
