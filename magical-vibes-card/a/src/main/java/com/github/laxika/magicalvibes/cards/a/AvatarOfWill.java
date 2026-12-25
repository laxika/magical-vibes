package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "PCY", collectorNumber = "30")
public class AvatarOfWill extends Card {

    public AvatarOfWill() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.noCardsInHand()), new ReduceOwnCastCostEffect(new Fixed(6))));
    }
}
