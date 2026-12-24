package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "RAV", collectorNumber = "7")
@CardRegistration(set = "MOC", collectorNumber = "177")
public class ChantOfVituGhazi extends Card {

    public ChantOfVituGhazi() {
        addSpellEffect(PreventDamageEffect.dealtBy(new PermanentIsCreaturePredicate())
                .andThen(new GainLifeEffect(new EventValue())));
    }
}
