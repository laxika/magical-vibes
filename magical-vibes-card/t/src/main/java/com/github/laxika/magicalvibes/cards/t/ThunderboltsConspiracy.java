package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSH", collectorNumber = "117")
public class ThunderboltsConspiracy extends Card {

    public ThunderboltsConspiracy() {
        addTrigger(Triggers.dies(
                        new PermanentHasSubtypePredicate(CardSubtype.VILLAIN),
                        ObjectRelation.YOU_CONTROL),
                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).withCounters(CounterType.FINALITY, 1)
                        .enteringWith(new GrantSubtypeEffect(CardSubtype.HERO, Subjects.target())));
    }
}
