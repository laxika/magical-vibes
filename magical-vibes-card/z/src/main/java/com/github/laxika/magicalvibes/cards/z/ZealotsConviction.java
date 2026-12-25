package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.Set;

@CardRegistration(set = "ONE", collectorNumber = "39")
public class ZealotsConviction extends Card {

    public ZealotsConviction() {
        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(1, 1, Subjects.attachedCreature()))
                .addStaticEffect(new ConditionalEffect(
                        Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)),
                        new StaticBoostEffect(1, 0, Set.of(Keyword.FIRST_STRIKE), Subjects.attachedCreature())));
    }
}
