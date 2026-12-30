package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "M15", collectorNumber = "94")
@CardRegistration(set = "ZNC", collectorNumber = "41")
public class EndlessObedience extends Card {

    public EndlessObedience() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE)));
    }
}
