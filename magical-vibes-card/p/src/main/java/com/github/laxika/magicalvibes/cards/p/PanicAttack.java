package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "M10", collectorNumber = "150")
@CardRegistration(set = "9ED", collectorNumber = "207")
@CardRegistration(set = "8ED", collectorNumber = "209")
@CardRegistration(set = "PCY", collectorNumber = "98")
public class PanicAttack extends Card {

    public PanicAttack() {
        target(TargetFilters.creature(), 0, 3)
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
