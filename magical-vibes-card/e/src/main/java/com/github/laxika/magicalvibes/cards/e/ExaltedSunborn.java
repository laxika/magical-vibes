package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MultiplyTokenCreationEffect;

@CardRegistration(set = "EOE", collectorNumber = "15")
public class ExaltedSunborn extends Card {

    public ExaltedSunborn() {
        addStaticEffect(new MultiplyTokenCreationEffect(2));
        addCastingOption(new AlternateHandCast("{1}{W}"));
    }
}
