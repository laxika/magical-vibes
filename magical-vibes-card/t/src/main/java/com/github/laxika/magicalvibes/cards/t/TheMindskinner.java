package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DSK", collectorNumber = "66")
public class TheMindskinner extends Card {

    public TheMindskinner() {
        addStaticEffect(new CantBeBlockedEffect());
        addStaticEffect(PreventDamageEffect.to(Subjects.eachOpponent()).fromSourcesYouControl().andThen(
                PreventionRider.of(new MillEffect(new EventValue(), Subjects.eachOpponent())).countingUnpreventable()));
    }
}
