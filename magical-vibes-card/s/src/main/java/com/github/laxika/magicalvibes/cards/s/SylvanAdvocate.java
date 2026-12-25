package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "OGW", collectorNumber = "144")
@CardRegistration(set = "DDU", collectorNumber = "23")
@CardRegistration(set = "ZNC", collectorNumber = "84")
public class SylvanAdvocate extends Card {

    public SylvanAdvocate() {
        Condition sixLands = Conditions.controlsAtLeast(6, new PermanentIsLandPredicate());

        addStaticEffect(new ConditionalEffect(sixLands,
                new StaticBoostEffect(2, 2, Subjects.source())));
        addStaticEffect(new ConditionalEffect(sixLands,
                new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl(), new PermanentIsLandPredicate())));
    }
}
