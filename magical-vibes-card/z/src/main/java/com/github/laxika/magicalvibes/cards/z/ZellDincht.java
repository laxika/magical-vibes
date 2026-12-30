package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.PlaysAdditionalLandEachTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "170")
@CardRegistration(set = "FIN", collectorNumber = "468")
@CardRegistration(set = "FIN", collectorNumber = "586")
@CardRegistration(set = "FIN", collectorNumber = "587")
public class ZellDincht extends Card {

    public ZellDincht() {
        addStaticEffect(new PlaysAdditionalLandEachTurnEffect(1));

        PermanentCount landsYouControl =
                new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER);
        addStaticEffect(BoostEffect.self(landsYouControl, new Fixed(0)));

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                ReturnToHandEffect.oneChosenBy(Subjects.you(), new PermanentIsLandPredicate(), "a land you control"));
    }
}
