package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SOK", collectorNumber = "106")
public class IntoTheFray extends Card {

    public IntoTheFray() {
        target(TargetFilters.creature())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target()));
        addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, "{R}"));
    }
}
