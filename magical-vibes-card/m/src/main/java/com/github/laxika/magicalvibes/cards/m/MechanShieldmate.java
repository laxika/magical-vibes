package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "EOE", collectorNumber = "65")
public class MechanShieldmate extends Card {

    public MechanShieldmate() {
        addStaticEffect(new ConditionalEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(1, new CardTypePredicate(CardType.ARTIFACT)),
                new CanAttackAsThoughNoDefenderEffect()));
    }
}
