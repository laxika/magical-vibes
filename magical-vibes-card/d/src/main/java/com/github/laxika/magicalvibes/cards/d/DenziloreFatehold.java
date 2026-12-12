package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Denzilore, Fatehold (FRA 128). */
@CardRegistration(set = "FRA", collectorNumber = "128")
public class DenziloreFatehold extends Card {

    public DenziloreFatehold() {
        // Whenever you scry or surveil, put a +1/+1 counter on each creature you control.
        addTrigger(List.of(Triggers.youScry(), Triggers.youSurveil()),
                PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentIsCreaturePredicate()));
    }
}
