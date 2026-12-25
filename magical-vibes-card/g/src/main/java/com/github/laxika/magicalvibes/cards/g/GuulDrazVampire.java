package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "ZEN", collectorNumber = "93")
public class GuulDrazVampire extends Card {

    public GuulDrazVampire() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.lifeAtMost(10)),
                new StaticBoostEffect(2, 1, Set.of(Keyword.INTIMIDATE), Subjects.source())));
    }
}
