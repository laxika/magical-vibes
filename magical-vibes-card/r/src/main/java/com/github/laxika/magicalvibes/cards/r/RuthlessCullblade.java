package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "WWK", collectorNumber = "65")
public class RuthlessCullblade extends Card {

    public RuthlessCullblade() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.lifeAtMost(10)),
                new StaticBoostEffect(2, 1, Subjects.source())));
    }
}
