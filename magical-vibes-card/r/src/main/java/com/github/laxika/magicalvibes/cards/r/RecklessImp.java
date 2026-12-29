package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;

@CardRegistration(set = "DTK", collectorNumber = "115")
public class RecklessImp extends Card {

    public RecklessImp() {
        addCastingOption(new AlternateHandCast("{1}{B}"));
        addStaticEffect(new CantBlockEffect());
    }
}
