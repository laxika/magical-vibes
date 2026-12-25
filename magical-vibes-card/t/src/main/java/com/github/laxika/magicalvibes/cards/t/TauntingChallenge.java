package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "PTK", collectorNumber = "152")
@CardRegistration(set = "TLE", collectorNumber = "46")
public class TauntingChallenge extends Card {

    public TauntingChallenge() {
        // All creatures able to block target creature this turn do so.
        target(TargetFilters.creature()).addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new MustBeBlockedByAllCreaturesEffect(), Subjects.target()));
    }
}
