package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "266")
public class TitanbonesToweringHeart extends Card {

    public TitanbonesToweringHeart() {
        // Whenever you gain life, put two +1/+1 counters on Titanbones.
        addTrigger(Triggers.youGainLife(), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2));

        // When you discard this card, you gain 3 life.
        addTrigger(Triggers.youDiscardThisCard(), new GainLifeEffect(3));
    }
}
