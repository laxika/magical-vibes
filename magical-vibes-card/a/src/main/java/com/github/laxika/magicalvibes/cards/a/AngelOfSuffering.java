package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SNC", collectorNumber = "67")
public class AngelOfSuffering extends Card {

    public AngelOfSuffering() {
        addStaticEffect(PreventDamageEffect.toYou().andThen(PreventionRider.of(
                new MillEffect(new Scaled(new EventValue(), 2), Subjects.you())).countingUnpreventable()));
    }
}
