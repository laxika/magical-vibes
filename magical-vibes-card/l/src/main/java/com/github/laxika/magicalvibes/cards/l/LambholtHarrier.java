package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "145")
@CardRegistration(set = "DBL", collectorNumber = "145")
public class LambholtHarrier extends Card {

    public LambholtHarrier() {
        addActivatedAbility(new ActivatedAbility(false, "{3}{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{3}{R}: Target creature can't block this turn.",
                TargetFilters.creature()));
    }
}
