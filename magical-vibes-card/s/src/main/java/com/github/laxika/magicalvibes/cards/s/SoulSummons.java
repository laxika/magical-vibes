package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "FRF", collectorNumber = "26")
public class SoulSummons extends Card {

    public SoulSummons() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
    }
}
