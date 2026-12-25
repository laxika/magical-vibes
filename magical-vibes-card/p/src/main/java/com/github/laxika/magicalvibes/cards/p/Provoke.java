package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "STH", collectorNumber = "113")
@CardRegistration(set = "TPR", collectorNumber = "186")
@CardRegistration(set = "VMA", collectorNumber = "225")
public class Provoke extends Card {

    public Provoke() {
        target(TargetFilters.creatureAnOpponentControls())
                .addSpellEffect(new UntapPermanentsEffect(Subjects.target()))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(),
                        Subjects.target()))
                .addSpellEffect(new DrawCardEffect(1));
    }
}
