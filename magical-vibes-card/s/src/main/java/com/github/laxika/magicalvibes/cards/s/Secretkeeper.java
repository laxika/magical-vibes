package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "SOK", collectorNumber = "54")
public class Secretkeeper extends Card {

    public Secretkeeper() {
        addStaticEffect(new ConditionalEffect(
                Conditions.eachOpponentHasLess(new CardsInHand(CountScope.CONTROLLER)),
                new StaticBoostEffect(2, 2, Set.of(Keyword.FLYING), Subjects.source())));
    }
}
