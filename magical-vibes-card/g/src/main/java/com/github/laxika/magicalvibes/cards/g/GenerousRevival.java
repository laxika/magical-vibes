package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "8")
public class GenerousRevival extends Card {

    public GenerousRevival() {
        // Return target creature card with mana value 3 or less from your graveyard to the battlefield
        // with an additional +1/+1 counter on it.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardMaxManaValuePredicate(3))))
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1));

        // Flashback {4}{W}
        addCastingOption(new FlashbackCast("{4}{W}"));
    }
}
