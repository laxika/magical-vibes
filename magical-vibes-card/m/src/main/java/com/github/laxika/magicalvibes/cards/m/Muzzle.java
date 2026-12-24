package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "MMQ", collectorNumber = "30")
public class Muzzle extends Card {

    public Muzzle() {
        target(TargetFilters.creature()).addStaticEffect(PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()));
    }
}
