package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "WAR", collectorNumber = "223")
@CardRegistration(set = "WHO", collectorNumber = "238")
@CardRegistration(set = "WHO", collectorNumber = "478")
@CardRegistration(set = "WHO", collectorNumber = "829")
@CardRegistration(set = "WHO", collectorNumber = "1069")
@CardRegistration(set = "MOC", collectorNumber = "340")
@CardRegistration(set = "DSC", collectorNumber = "237")
@CardRegistration(set = "TDC", collectorNumber = "308")
@CardRegistration(set = "DMC", collectorNumber = "173")
@CardRegistration(set = "BLC", collectorNumber = "262")
@CardRegistration(set = "SCD", collectorNumber = "252")
public class TimeWipe extends Card {

    public TimeWipe() {
        addSpellEffect(ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsCreaturePredicate(), "a creature you control"));
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate()));
    }
}
