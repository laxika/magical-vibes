package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DoubleCountersOnTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "121")
public class TheFirstTyrannicWar extends Card {

    public TheFirstTyrannicWar() {
        addTrigger(Triggers.chapter(1),
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card",
                        put -> put.withCountersIf(new CardHasXInManaCostPredicate(), CounterType.PLUS_ONE_PLUS_ONE,
                                new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER))));
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.chapter(2), new DoubleCountersOnTargetPermanentEffect());
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.chapter(3), new DoubleCountersOnTargetPermanentEffect());
    }
}
