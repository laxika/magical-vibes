package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "KTK", collectorNumber = "173")
@CardRegistration(set = "SOA", collectorNumber = "63")
@CardRegistration(set = "MKC", collectorNumber = "205")
public class DeflectingPalm extends Card {

    public DeflectingPalm() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime()
                .andThen(DealDamageEffect.to(Subjects.triggeringPlayer(), new EventValue())))
                .forEach(this::addSpellEffect);
    }
}
