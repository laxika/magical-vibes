package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LEG", collectorNumber = "208")
public class SylvanParadise extends Card {

    public SylvanParadise() {
        target(TargetFilters.creature(), 1, Integer.MAX_VALUE)
                .addSpellEffect(BecomeColorsEffect.of(CardColor.GREEN, Subjects.allTargets(), Duration.UNTIL_END_OF_TURN));
    }
}
