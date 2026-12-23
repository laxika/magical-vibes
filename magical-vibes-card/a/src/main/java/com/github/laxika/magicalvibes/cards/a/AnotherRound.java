package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;

@CardRegistration(set = "OTJ", collectorNumber = "1")
public class AnotherRound extends Card {

    public AnotherRound() {
        // The process once, then X more times.
        addSpellEffect(new RepeatEffect(new Sum(new XValue(), new Fixed(1)),
                FlickerEffect.flickerControllersAnyNumberCreatures()));
    }
}
