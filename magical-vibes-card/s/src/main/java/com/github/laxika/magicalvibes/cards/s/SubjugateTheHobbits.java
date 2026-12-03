package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "24")
@CardRegistration(set = "LTC", collectorNumber = "107")
@CardRegistration(set = "LTC", collectorNumber = "426")
public class SubjugateTheHobbits extends Card {

    public SubjugateTheHobbits() {
        PermanentPredicate eligibleCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentMaxManaValuePredicate(3),
                new PermanentNotPredicate(new PermanentIsCommanderPredicate())
        ));
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allPermanents(), eligibleCreature),
                Duration.PERMANENT));
    }
}
