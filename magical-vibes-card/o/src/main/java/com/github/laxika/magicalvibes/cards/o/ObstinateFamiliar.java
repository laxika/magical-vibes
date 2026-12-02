package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;

@CardRegistration(set = "ODY", collectorNumber = "210")
public class ObstinateFamiliar extends Card {

    public ObstinateFamiliar() {
        addStaticEffect(DrawReplacementEffect.mayInstead());
    }
}
