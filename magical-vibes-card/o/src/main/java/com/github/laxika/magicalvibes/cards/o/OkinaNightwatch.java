package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SOK", collectorNumber = "140")
public class OkinaNightwatch extends Card {

    public OkinaNightwatch() {
        addStaticEffect(new ConditionalEffect(
                Conditions.eachOpponentHasLess(new CardsInHand(CountScope.CONTROLLER)),
                new StaticBoostEffect(3, 3, Subjects.source())));
    }
}
