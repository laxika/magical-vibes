package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "STH", collectorNumber = "102")
@CardRegistration(set = "SLD", collectorNumber = "408")
@CardRegistration(set = "SPG", collectorNumber = "126")
@CardRegistration(set = "C16", collectorNumber = "143")
public class Burgeoning extends Card {

    public Burgeoning() {
        addTrigger(Triggers.opponentPlaysLand(), new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield?"
        ));
    }
}
