package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BRO", collectorNumber = "210")
public class FallajiVanguard extends Card {

    public FallajiVanguard() {
        target(TargetFilters.creature())
                .addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL), BoostEffect.target(2, 0));
    }
}
