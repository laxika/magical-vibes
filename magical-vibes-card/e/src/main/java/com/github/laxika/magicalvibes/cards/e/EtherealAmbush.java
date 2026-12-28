package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "FRF", collectorNumber = "152")
public class EtherealAmbush extends Card {

    public EtherealAmbush() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
        addSpellEffect(PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
    }
}
