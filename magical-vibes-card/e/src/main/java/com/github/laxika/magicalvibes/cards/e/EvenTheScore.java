package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnColoredCastCostEffect;

@CardRegistration(set = "SNC", collectorNumber = "42")
public class EvenTheScore extends Card {

    public EvenTheScore() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.cardsDrawnThisTurnAtLeast(4)),
                new ReduceOwnColoredCastCostEffect(ManaColor.BLUE, new Fixed(3))));
        addSpellEffect(new DrawCardEffect(new XValue()));
    }
}
