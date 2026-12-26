package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SNC", collectorNumber = "226")
public class SyndicateInfiltrator extends Card {

    public SyndicateInfiltrator() {
        addStaticEffect(new ConditionalEffect(
                Conditions.manaValuesInGraveyardAtLeast(5),
                new StaticBoostEffect(2, 2, Subjects.source())));
    }
}
