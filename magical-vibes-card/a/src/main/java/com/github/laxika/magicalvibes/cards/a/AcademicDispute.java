package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LearnEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "STX", collectorNumber = "91")
public class AcademicDispute extends Card {

    public AcademicDispute() {
        target(TargetFilters.creature())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(),
                        Subjects.target()))
                .addSpellEffect(new MayEffect(
                        new GrantKeywordEffect(Keyword.REACH, Subjects.target()),
                        "Have it gain reach until end of turn?"));

        addSpellEffect(new LearnEffect());
    }
}
