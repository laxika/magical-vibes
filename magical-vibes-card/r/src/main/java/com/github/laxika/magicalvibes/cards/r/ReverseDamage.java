package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

@CardRegistration(set = "4ED", collectorNumber = "45")
@CardRegistration(set = "2ED", collectorNumber = "36")
@CardRegistration(set = "3ED", collectorNumber = "35")
@CardRegistration(set = "9ED", collectorNumber = "35")
@CardRegistration(set = "5ED", collectorNumber = "55")
@CardRegistration(set = "7ED", collectorNumber = "34")
@CardRegistration(set = "6ED", collectorNumber = "39")
@CardRegistration(set = "ITP", collectorNumber = "7")
@CardRegistration(set = "RQS", collectorNumber = "7")
@CardRegistration(set = "SUM", collectorNumber = "35")
@CardRegistration(set = "LEA", collectorNumber = "35")
@CardRegistration(set = "LEB", collectorNumber = "36")
public class ReverseDamage extends Card {

    public ReverseDamage() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime().andThen(new GainLifeEffect(new EventValue())))
                .forEach(this::addSpellEffect);
    }
}
