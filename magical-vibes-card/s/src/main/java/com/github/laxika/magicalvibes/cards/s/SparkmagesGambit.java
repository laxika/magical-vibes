package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "OGW", collectorNumber = "117")
@CardRegistration(set = "2X2", collectorNumber = "124")
public class SparkmagesGambit extends Card {

    public SparkmagesGambit() {
        target(TargetFilters.creature(), 0, 2)
                .addSpellEffect(DealDamageEffect.toEachTarget(new Fixed(1)))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
