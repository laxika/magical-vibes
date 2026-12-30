package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "PTK", collectorNumber = "4")
@CardRegistration(set = "ME3", collectorNumber = "11")
public class FalseDefeat extends Card {

    public FalseDefeat() {
        // Return target creature card from your graveyard to the battlefield.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
    }
}
