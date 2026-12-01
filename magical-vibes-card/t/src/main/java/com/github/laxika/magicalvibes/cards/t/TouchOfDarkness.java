package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LEG", collectorNumber = "122")
public class TouchOfDarkness extends Card {

    public TouchOfDarkness() {
        target(TargetFilters.creature(), 1, 99)
                .addSpellEffect(BecomeColorsEffect.of(CardColor.BLACK, Subjects.allTargets(), Duration.UNTIL_END_OF_TURN));
    }
}
