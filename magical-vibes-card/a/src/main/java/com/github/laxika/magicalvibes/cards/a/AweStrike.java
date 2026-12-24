package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

@CardRegistration(set = "MRD", collectorNumber = "6")
public class AweStrike extends Card {

    public AweStrike() {
        addSpellEffect(PreventDamageEffect.allByTargetCreatures().onlyNextTime()
                .andThen(new GainLifeEffect(new EventValue())));
    }
}
