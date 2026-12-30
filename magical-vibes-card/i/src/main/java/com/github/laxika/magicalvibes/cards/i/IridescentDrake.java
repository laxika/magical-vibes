package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "UDS", collectorNumber = "35")
@CardRegistration(set = "UMA", collectorNumber = "59")
public class IridescentDrake extends Card {

    public IridescentDrake() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsOntoBattlefieldEffect.targetFromAGraveyard(
                new CardIsAuraPredicate())
                .attachedTo(Subjects.source()));
    }
}
