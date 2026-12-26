package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "SOI", collectorNumber = "27")
public class MoorlandDrifter extends Card {

    public MoorlandDrifter() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(),
                new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING), Subjects.source())));
    }
}
