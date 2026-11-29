package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "386")
public class RenegadeReaper extends Card {

    public RenegadeReaper() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MillEffect(4, Subjects.you()),
                new ConditionalEffect(
                        HappenedThisWay.toACard(StepKind.MILL, new CardSubtypePredicate(CardSubtype.ANGEL)),
                        new GainLifeEffect(4)));
    }
}
