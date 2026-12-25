package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "XLN", collectorNumber = "188")
public class EmergentGrowth extends Card {

    public EmergentGrowth() {
        addSpellEffect(BoostEffect.target(5, 5));
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedIfAbleEffect(), Subjects.target()));
    }
}
