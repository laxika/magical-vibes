package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "176")
public class WaywardGuideBeast extends Card {

    public WaywardGuideBeast() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                ReturnToHandEffect.oneChosenBy(Subjects.you(), new PermanentIsLandPredicate(), "a land you control"));
    }
}
