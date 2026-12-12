package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "FRA", collectorNumber = "16")
public class PredictivePreparations extends Card {

    public PredictivePreparations() {
        // Put a +1/+1 counter on each of one or two target creatures.
        target(TargetFilters.creature(), 1, 2)
                .addSpellEffect(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
        // Flashback {3}{W}
        addCastingOption(new FlashbackCast("{3}{W}"));
    }
}
