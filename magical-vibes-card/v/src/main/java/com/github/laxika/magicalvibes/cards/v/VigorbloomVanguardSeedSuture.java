package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SeedSuture;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

/** Vigorbloom Vanguard // Seed Suture (FRA 161). */
@CardRegistration(set = "FRA", collectorNumber = "161")
public class VigorbloomVanguardSeedSuture extends Card {

    public VigorbloomVanguardSeedSuture() {
        setBackFaceCard(new SeedSuture());
        addStaticEffect(new BecomePreparedEffect());

        // Each creature you control with a +1/+1 counter on it has vigilance.
        addStaticEffect(new GrantKeywordEffect(
                Keyword.VIGILANCE,
                Subjects.creaturesYouControl(),
                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "SeedSuture";
    }
}
