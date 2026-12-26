package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSH", collectorNumber = "231")
public class TheSuperHeroCivilWar extends Card {

    public TheSuperHeroCivilWar() {
        target(TargetFilters.creature(), 0, 2)
                .addTrigger(Triggers.chapter(1),
                        new GainControlOfTargetEffect(Duration.WHILE_SOURCE_REMAINS).withinTotalManaValue(6));

        addTrigger(Triggers.chapter(2),
                BoostEffect.creaturesYouControl(1, 1),
                new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.creaturesYouControl()));

        // "Up to one other target creature": never the creature you control chosen first.
        setMultiTargetConstraint(MultiTargetConstraint.DISTINCT_TARGETS);
        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(3), new FightTargetsEffect(1, 2));
    }
}
