package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ROE", collectorNumber = "40")
@CardRegistration(set = "DDP", collectorNumber = "7")
@CardRegistration(set = "AA2", collectorNumber = "2")
@CardRegistration(set = "MB1", collectorNumber = "190")
public class Oust extends Card {

    public Oust() {
        target(TargetFilters.creature())
                .addSpellEffect(new PutTargetPermanentIntoLibraryNFromTopEffect(1))
                .addSpellEffect(new GainLifeEffect(3, Subjects.controllerOf(Subjects.target())));
    }
}
