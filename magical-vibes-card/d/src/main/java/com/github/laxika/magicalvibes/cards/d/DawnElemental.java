package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SCG", collectorNumber = "7")
public class DawnElemental extends Card {

    public DawnElemental() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()));
    }
}
