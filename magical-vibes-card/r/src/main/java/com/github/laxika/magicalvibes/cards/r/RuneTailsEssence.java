package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;

public class RuneTailsEssence extends Card {

    public RuneTailsEssence() {
        addStaticEffect(PreventDamageEffect.to(Subjects.creaturesYouControl()));
    }
}
