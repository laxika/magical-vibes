package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

@CardRegistration(set = "DST", collectorNumber = "4")
public class Hallow extends Card {

    public Hallow() {
        addSpellEffect(PreventDamageEffect.allByTargetSpell().andThen(new GainLifeEffect(new EventValue())));
    }
}
