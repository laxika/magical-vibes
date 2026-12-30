package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "ICE", collectorNumber = "295")
@CardRegistration(set = "ME1", collectorNumber = "146")
public class HymnOfRebirth extends Card {

    public HymnOfRebirth() {
        // Put target creature card from a graveyard onto the battlefield under your control.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE)));
    }
}
