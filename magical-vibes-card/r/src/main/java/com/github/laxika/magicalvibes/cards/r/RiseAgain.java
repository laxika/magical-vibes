package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "M21", collectorNumber = "119")
public class RiseAgain extends Card {

    public RiseAgain() {
        // Return target creature card from your graveyard to the battlefield.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
    }
}
