package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MiracleCast;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "AVR", collectorNumber = "191")
public class RevengeOfTheHunted extends Card {

    public RevengeOfTheHunted() {
        // Miracle {G}
        addCastingOption(new MiracleCast("{G}"));

        // Until end of turn, target creature gets +6/+6 and gains trample,
        // and all creatures able to block it this turn do so.
        target(TargetFilters.creature())
                .addSpellEffect(BoostEffect.target(6, 6))
                .addSpellEffect(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target()))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedByAllCreaturesEffect(),
                        Subjects.target()));
    }
}
