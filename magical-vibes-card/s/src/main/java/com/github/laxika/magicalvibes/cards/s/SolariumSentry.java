package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "148")
public class SolariumSentry extends Card {

    public SolariumSentry() {
        // Whenever an opponent casts a spell with mana value 2 or less, you gain 2 life.
        addTrigger(Triggers.opponentCastsSpell().withFilter(new CardMaxManaValuePredicate(2, true)),
                new GainLifeEffect(2));
    }
}
