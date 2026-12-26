package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "THB", collectorNumber = "160")
public class TheTriumphOfAnax extends Card {

    public TheTriumphOfAnax() {
        addChapterPowerAndTrample(1);
        addChapterPowerAndTrample(2);
        addChapterPowerAndTrample(3);

        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.chapter(4), new FightTargetsEffect(3, 4));
    }

    private void addChapterPowerAndTrample(int chapter) {
        target(TargetFilters.creature())
                .addTrigger(Triggers.chapter(chapter),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target()),
                        BoostEffect.target(
                                new CountersOnSource(CounterType.LORE), new Fixed(0)));
    }
}
