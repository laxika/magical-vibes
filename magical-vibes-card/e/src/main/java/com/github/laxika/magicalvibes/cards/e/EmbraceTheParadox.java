package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "SOS", collectorNumber = "186")
public class EmbraceTheParadox extends Card {

    public EmbraceTheParadox() {
        // Draw three cards. You may put a land card from your hand onto the battlefield tapped.
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield tapped?"
        ));
    }
}
