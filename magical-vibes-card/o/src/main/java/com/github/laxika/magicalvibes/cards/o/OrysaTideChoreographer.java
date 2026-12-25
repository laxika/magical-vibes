package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.amount.TotalToughnessOfControlledCreatures;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOS", collectorNumber = "62")
public class OrysaTideChoreographer extends Card {

    public OrysaTideChoreographer() {
        // This spell costs {3} less to cast if creatures you control have total toughness 10 or greater.
        addStaticEffect(new ReduceOwnCastCostEffect(
                new FixedIfCondition(
                        AmountComparison.atLeast(new TotalToughnessOfControlledCreatures(), 10), 3, 0)));

        // When Orysa enters, draw two cards.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect(2));
    }
}
