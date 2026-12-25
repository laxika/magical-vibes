package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "LCI", collectorNumber = "75")
public class ShipwreckSentry extends Card {

    public ShipwreckSentry() {
        addStaticEffect(new ConditionalEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(1, new CardTypePredicate(CardType.ARTIFACT)),
                new CanAttackAsThoughNoDefenderEffect()));
    }
}
