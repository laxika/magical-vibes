package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WAR", collectorNumber = "149")
@CardRegistration(set = "RVR", collectorNumber = "131")
@CardRegistration(set = "TDC", collectorNumber = "245")
public class ArborealGrazer extends Card {

    public ArborealGrazer() {
        // When this creature enters, you may put a land card from your hand onto the battlefield tapped.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield tapped?"));
    }
}
