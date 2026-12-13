package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "224")
public class WayOfTheMindSculptor extends Card {

    public WayOfTheMindSculptor() {
        // When Way of the Mind Sculptor enters, empower Jace 5.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(5));

        // Whenever you activate a loyalty ability, if you removed two or more loyalty counters to activate it,
        // draw a card.
        addTrigger(Triggers.youActivateAbility()
                        .withKind(AbilityTrigger.AbilityKind.LOYALTY)
                        .withPayment(AbilityTrigger.ActivationPayment.TWO_OR_MORE_LOYALTY_COUNTERS),
                new DrawCardEffect(1));
    }
}
