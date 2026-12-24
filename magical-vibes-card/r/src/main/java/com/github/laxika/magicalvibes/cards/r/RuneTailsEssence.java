package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

public class RuneTailsEssence extends Card {

    public RuneTailsEssence() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.creaturesYouControl()));
    }
}
