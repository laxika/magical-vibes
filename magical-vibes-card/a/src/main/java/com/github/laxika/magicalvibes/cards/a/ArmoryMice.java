package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WOE", collectorNumber = "3")
public class ArmoryMice extends Card {

    public ArmoryMice() {
        addStaticEffect(new ConditionalEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(2,
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                new StaticBoostEffect(0, 2, Subjects.source())));
    }
}
