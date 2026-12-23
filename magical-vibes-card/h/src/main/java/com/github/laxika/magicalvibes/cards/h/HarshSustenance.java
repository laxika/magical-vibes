package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "FRF", collectorNumber = "154")
public class HarshSustenance extends Card {

    public HarshSustenance() {
        DeterminedOnce creaturesYouControl = new DeterminedOnce(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER));
        addSpellEffect(DealDamageEffect.toAnyTarget(creaturesYouControl));
        addSpellEffect(new GainLifeEffect(creaturesYouControl));
    }
}
