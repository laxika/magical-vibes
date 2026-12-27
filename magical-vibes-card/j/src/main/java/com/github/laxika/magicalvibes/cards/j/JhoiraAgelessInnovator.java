package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "DMU", collectorNumber = "202")
public class JhoiraAgelessInnovator extends Card {

    public JhoiraAgelessInnovator() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        PutCountersEffect.onSelf(CounterType.INGENUITY, 2),
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.ARTIFACT),
                                new CardManaValueAtMostSourceCountersPredicate(CounterType.INGENUITY))), "an artifact card")
                ),
                "{T}: Put two ingenuity counters on Jhoira, then you may put an artifact card with mana value X "
                        + "or less from your hand onto the battlefield, where X is the number of ingenuity counters "
                        + "on Jhoira."
        ));
    }
}
