package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "175")
public class BertaWiseExtrapolator extends Card {

    public BertaWiseExtrapolator() {
        // Increment is driven automatically by the Scryfall-loaded INCREMENT keyword; no effect needed.

        // Whenever one or more +1/+1 counters are put on Berta, add one mana of any color.
        addTrigger(Triggers.plusOneCountersPutOnThis(), new AwardAnyColorManaEffect());

        // {X}, {T}: Create a 0/0 green and blue Fractal creature token and put X +1/+1 counters on it.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{X}",
                List.of(
                        CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE), CardSubtype.FRACTAL),
                        new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                                new XValue())),
                "{X}, {T}: Create a 0/0 green and blue Fractal creature token and put X +1/+1 counters on it."
        ));
    }
}
