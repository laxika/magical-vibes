package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "STX", collectorNumber = "184")
@CardRegistration(set = "SOC", collectorNumber = "308")
@CardRegistration(set = "DSC", collectorNumber = "216")
@CardRegistration(set = "M3C", collectorNumber = "260")
public class EurekaMoment extends Card {

    public EurekaMoment() {
        addSpellEffect(new DrawCardEffect(2));
        addSpellEffect(new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield?"));
    }
}
