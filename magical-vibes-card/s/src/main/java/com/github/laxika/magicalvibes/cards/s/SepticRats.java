package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MBS", collectorNumber = "55")
public class SepticRats extends Card {

    public SepticRats() {
        // Whenever Septic Rats attacks, if defending player is poisoned,
        // Septic Rats gets +1/+1 until end of turn.
        // (Infect is auto-loaded from Scryfall.)
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.defendingPlayer(Conditions.poisonCountersAtLeast(1))),
                BoostEffect.self(1, 1));
    }
}
