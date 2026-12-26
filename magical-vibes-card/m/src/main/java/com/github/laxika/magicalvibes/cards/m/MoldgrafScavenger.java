package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "SOI", collectorNumber = "218")
public class MoldgrafScavenger extends Card {

    public MoldgrafScavenger() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(),
                new StaticBoostEffect(3, 0, Set.of(), Subjects.source())));
    }
}
