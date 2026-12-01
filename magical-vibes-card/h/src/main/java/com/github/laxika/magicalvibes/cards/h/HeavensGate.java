package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LEG", collectorNumber = "19")
public class HeavensGate extends Card {

    public HeavensGate() {
        target(TargetFilters.creature(), 1, Integer.MAX_VALUE)
                .addSpellEffect(BecomeColorsEffect.of(CardColor.WHITE, Subjects.allTargets(), Duration.UNTIL_END_OF_TURN));
    }
}
