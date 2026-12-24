package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "CON", collectorNumber = "10")
public class MarkOfAsylum extends Card {

    public MarkOfAsylum() {
        // "Prevent all noncombat damage that would be dealt to creatures you control."
        addStaticEffect(PreventDamageEffect.to(Subjects.creaturesYouControl()).noncombatOnly());
    }
}
