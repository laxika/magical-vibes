package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "61")
@CardRegistration(set = "OM1", collectorNumber = "64")
public class PrisonBreak extends Card {

    public PrisonBreak() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE))
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1));

        addCastingOption(new GraveyardCast(null, "{3}{B}", List.of(), new CardDiscardedThisTurn()));
    }
}
