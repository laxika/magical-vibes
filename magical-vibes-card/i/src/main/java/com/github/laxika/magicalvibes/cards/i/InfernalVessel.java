package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FDN", collectorNumber = "63")
public class InfernalVessel extends Card {

    public InfernalVessel() {
        addTrigger(Triggers.dies(
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.DEMON)),
                        ObjectRelation.THIS),
                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).withCounters(CounterType.PLUS_ONE_PLUS_ONE, 2)
                        .enteringWith(new GrantSubtypeEffect(CardSubtype.DEMON, Subjects.target())));
    }
}
