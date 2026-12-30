package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ProliferateEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ONE", collectorNumber = "112")
public class VatEmergence extends Card {

    public VatEmergence() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new ProliferateEffect());
    }
}
