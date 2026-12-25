package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "FIN", collectorNumber = "72")
public class ScorpionSentinel extends Card {

    public ScorpionSentinel() {
        addStaticEffect(new ConditionalEffect(
                Conditions.controlsAtLeast(7, new PermanentIsLandPredicate()),
                new StaticBoostEffect(3, 0, Subjects.source())));
    }
}
