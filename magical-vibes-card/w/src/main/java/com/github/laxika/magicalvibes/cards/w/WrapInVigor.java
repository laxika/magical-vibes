package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "FUT", collectorNumber = "141")
public class WrapInVigor extends Card {

    public WrapInVigor() {
        addSpellEffect(RegenerateEffect.each(Subjects.creaturesYouControl()));
    }
}
