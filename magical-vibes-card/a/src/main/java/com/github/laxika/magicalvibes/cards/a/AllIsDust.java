package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "ROE", collectorNumber = "1")
@CardRegistration(set = "MM2", collectorNumber = "1")
@CardRegistration(set = "SLD", collectorNumber = "268")
@CardRegistration(set = "UMA", collectorNumber = "1")
@CardRegistration(set = "M3C", collectorNumber = "152")
@CardRegistration(set = "FDC", collectorNumber = "9")
public class AllIsDust extends Card {

    public AllIsDust() {
        addSpellEffect(new SacrificeSelfEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentNotPredicate(new PermanentIsColorlessPredicate())), Subjects.eachPlayer()));
    }
}
