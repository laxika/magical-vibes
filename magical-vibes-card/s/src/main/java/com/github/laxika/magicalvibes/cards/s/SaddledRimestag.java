package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MH1", collectorNumber = "177")
public class SaddledRimestag extends Card {

    public SaddledRimestag() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anotherPermanentEnteredThisTurn(new CardTypePredicate(CardType.CREATURE)),
                new StaticBoostEffect(2, 2, Subjects.source())));
    }
}
