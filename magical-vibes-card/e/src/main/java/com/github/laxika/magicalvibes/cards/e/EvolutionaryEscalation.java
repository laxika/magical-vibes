package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C16", collectorNumber = "22")
public class EvolutionaryEscalation extends Card {

    public EvolutionaryEscalation() {
        PutCountersEffect counters = new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 3);
        target(TargetFilters.creatureYouControl()).bindEffect(counters);
        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.upkeep(ActivePlayer.YOU), counters);
    }
}
