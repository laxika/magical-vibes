package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "DGM", collectorNumber = "86")
public class MorgueBurst extends Card {

    public MorgueBurst() {
        // Return target creature card from your graveyard to your hand.
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));

        // Morgue Burst deals damage to any target equal to the power of the card returned this way.
        addSpellEffect(DealDamageEffect.toAnyTarget(AmountThisWay.returnedPower()));
    }
}
