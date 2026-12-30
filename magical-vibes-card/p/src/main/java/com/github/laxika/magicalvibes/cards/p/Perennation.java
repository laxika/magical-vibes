package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "TDM", collectorNumber = "212")
public class Perennation extends Card {

    public Perennation() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardIsPermanentPredicate())
                .withEntryCounter(CounterType.HEXPROOF, 1, null)
                .withEntryCounter(CounterType.INDESTRUCTIBLE, 1, null));
    }
}
