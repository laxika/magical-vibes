package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "POR", collectorNumber = "157")
@CardRegistration(set = "P02", collectorNumber = "121")
@CardRegistration(set = "S99", collectorNumber = "124")
@CardRegistration(set = "ME4", collectorNumber = "141")
public class AlluringScent extends Card {

    public AlluringScent() {
        // All creatures able to block target creature this turn do so.
        target(TargetFilters.creature()).addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new MustBeBlockedByAllCreaturesEffect(), Subjects.target()));
    }
}
