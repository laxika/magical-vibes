package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "STX", collectorNumber = "57")
public class TeachingsOfTheArchaics extends Card {

    public TeachingsOfTheArchaics() {
        // The number of cards is chosen once, from hand sizes before any card is drawn.
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(new CardsInHand(CountScope.CONTROLLER)),
                new DrawCardEffect(new FixedIfCondition(
                        Conditions.anOpponentHasAtLeastMore(4, new CardsInHand(CountScope.CONTROLLER)), 3, 2))));
    }
}
