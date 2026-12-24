package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "M10", collectorNumber = "28")
@CardRegistration(set = "M11", collectorNumber = "26")
@CardRegistration(set = "M13", collectorNumber = "30")
@CardRegistration(set = "DDI", collectorNumber = "29")
public class SafePassage extends Card {

    public SafePassage() {
        addSpellEffect(PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()));
    }
}
