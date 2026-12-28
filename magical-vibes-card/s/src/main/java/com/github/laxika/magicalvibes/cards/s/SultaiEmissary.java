package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRF", collectorNumber = "85")
public class SultaiEmissary extends Card {

    public SultaiEmissary() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
    }
}
