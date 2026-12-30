package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ELD", collectorNumber = "83")
public class CauldronsGift extends Card {

    public CauldronsGift() {
        addSpellEffect(new ConditionalEffect(
                Conditions.spentToCastAtLeast(3, ManaColor.BLACK),
                new MillEffect(4, Subjects.you())));
        addSpellEffect(PutCardsOntoBattlefieldEffect.upToFromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card",
                put -> put.withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1)));
    }
}
