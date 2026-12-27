package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "236")
@CardRegistration(set = "LCI", collectorNumber = "306")
public class NicanzilCurrentConductor extends Card {

    public NicanzilCurrentConductor() {
        addTrigger(Triggers.creatureYouControlExplores().withFilter(new CardTypePredicate(CardType.LAND)),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardTypePredicate(CardType.LAND), "a land card"),
                        "Put a land card from your hand onto the battlefield tapped?"));
        addTrigger(Triggers.creatureYouControlExplores()
                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
