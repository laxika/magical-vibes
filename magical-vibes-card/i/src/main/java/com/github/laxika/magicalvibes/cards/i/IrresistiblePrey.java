package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ROE", collectorNumber = "188")
public class IrresistiblePrey extends Card {

    public IrresistiblePrey() {
        target(TargetFilters.creature())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedIfAbleEffect(),
                        Subjects.target()))
                .addSpellEffect(new DrawCardEffect(1));
    }
}
