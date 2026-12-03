package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "USG", collectorNumber = "176")
public class Brand extends Card {

    public Brand() {
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.ownedBy(Subjects.you(), new PermanentTruePredicate()),
                Duration.PERMANENT));
        addCycling("{2}");
    }
}
