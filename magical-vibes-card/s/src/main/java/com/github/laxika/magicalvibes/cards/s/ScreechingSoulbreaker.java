package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "65")
public class ScreechingSoulbreaker extends Card {

    public ScreechingSoulbreaker() {
        // Whenever this creature attacks, it deals 1 damage to each opponent and you gain 1 life.
        addTrigger(Triggers.attacks(), DealDamageEffect.to(Subjects.eachOpponent(), 1), new GainLifeEffect(1));
    }
}
