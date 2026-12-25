package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "EOE", collectorNumber = "57")
public class GigastormTitan extends Card {

    public GigastormTitan() {
        addStaticEffect(new ConditionalEffect(
                Conditions.castAnotherSpellThisTurn(),
                new ReduceOwnCastCostEffect(new Fixed(3))));
    }
}
