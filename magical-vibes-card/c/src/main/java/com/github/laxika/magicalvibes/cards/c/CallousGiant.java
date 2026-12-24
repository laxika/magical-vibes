package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "INV", collectorNumber = "139")
public class CallousGiant extends Card {

    public CallousGiant() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).preventing(new PreventedAmount.AllOfAtMost(3)));
    }
}
