package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "61")
public class OminousSeas extends Card {

    public OminousSeas() {
        addTrigger(Triggers.youDrawCard(), PutCountersEffect.onSelf(CounterType.FORESHADOW));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(8, CounterType.FORESHADOW),
                        CreateTokenEffect.creature("Kraken", 8, 8, CardColor.BLUE, CardSubtype.KRAKEN)
                ),
                "Remove eight foreshadow counters from Ominous Seas: Create an 8/8 blue Kraken creature token."
        ));

        addCycling("{2}");
    }
}
