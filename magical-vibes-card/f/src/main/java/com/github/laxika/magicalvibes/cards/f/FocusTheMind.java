package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TDM", collectorNumber = "45")
public class FocusTheMind extends Card {

    public FocusTheMind() {
        addStaticEffect(new ConditionalEffect(
                Conditions.castAnotherSpellThisTurn(),
                new ReduceOwnCastCostEffect(new Fixed(2))));
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(new DiscardEffect(1, Subjects.you()));
    }
}
