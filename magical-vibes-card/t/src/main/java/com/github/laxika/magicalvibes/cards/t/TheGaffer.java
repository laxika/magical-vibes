package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HOC", collectorNumber = "15")
@CardRegistration(set = "HOC", collectorNumber = "55")
@CardRegistration(set = "LTC", collectorNumber = "12")
@CardRegistration(set = "LTC", collectorNumber = "96")
@CardRegistration(set = "LTC", collectorNumber = "414")
public class TheGaffer extends Card {

    public TheGaffer() {
        // At the beginning of each end step, if you gained 3 or more life this turn, draw a card.
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.lifeGainedThisTurnAtLeast(3)),
                new DrawCardEffect(1));
    }
}
