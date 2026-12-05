package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourceCharacteristicCount;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;

@CardRegistration(set = "ARB", collectorNumber = "70")
@CardRegistration(set = "DMC", collectorNumber = "156")
public class KnightOfNewAlara extends Card {

    public KnightOfNewAlara() {
        // Each other multicolored creature you control gets +1/+1 for each of its colors.
        addStaticEffect(new DynamicStaticBoostEffect(SourceCharacteristicCount.colors(),
                SourceCharacteristicCount.colors(), Subjects.otherCreaturesYouControl(),
                new PermanentIsMulticoloredPredicate(), true));
    }
}
