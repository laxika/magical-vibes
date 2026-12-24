package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "AVR", collectorNumber = "15")
public class Defang extends Card {

    public Defang() {
        target(TargetFilters.creature()).addStaticEffect(PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()));
    }
}
