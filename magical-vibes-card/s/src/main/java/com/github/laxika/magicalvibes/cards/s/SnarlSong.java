package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "161")
public class SnarlSong extends Card {

    public SnarlSong() {
        // Converge creates two 0/0 green and blue Fractal creature tokens and puts X +1/+1
        // counters on each of them, where X is the number of colors spent to cast this spell.
        // Both Fractals are created by one instruction, so they are a single token-creation event.
        addSpellEffect(CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE),
                        CardSubtype.FRACTAL)
                        .withAmount(2));
        addSpellEffect(new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
        addSpellEffect(new GainLifeEffect(new XValue()));
    }
}
