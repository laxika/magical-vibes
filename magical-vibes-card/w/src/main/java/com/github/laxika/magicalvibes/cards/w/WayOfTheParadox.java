package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayAdditionalLandsEffect;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "267")
public class WayOfTheParadox extends Card {

    public WayOfTheParadox() {
        // When Way of the Paradox enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Whenever you activate a loyalty ability, you gain 1 life. You may play an additional land this turn.
        addTrigger(Triggers.youActivateAbility().withKind(AbilityTrigger.AbilityKind.LOYALTY),
                new GainLifeEffect(1), new PlayAdditionalLandsEffect(1));
    }
}
