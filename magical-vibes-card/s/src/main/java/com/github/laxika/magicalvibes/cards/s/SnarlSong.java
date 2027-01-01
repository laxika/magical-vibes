package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "161")
public class SnarlSong extends Card {

    public SnarlSong() {
        // Converge creates two 0/0 green and blue Fractal creature tokens and puts X +1/+1
        // counters on each of them, where X is the number of colors spent to cast this spell.
        // Both Fractals are created by one instruction, so they are a single token-creation event.
        addSpellEffect(new CreateXTokenWithXCountersEffect(
                CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE),
                        CardSubtype.FRACTAL)
                        .withAmount(2),
                new XValue(), CounterType.PLUS_ONE_PLUS_ONE));
        addSpellEffect(new GainLifeEffect(new XValue()));
    }
}
