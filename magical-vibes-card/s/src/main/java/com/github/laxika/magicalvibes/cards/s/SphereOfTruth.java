package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.CardColor;

import java.util.Set;

@CardRegistration(set = "ODY", collectorNumber = "52")
public class SphereOfTruth extends Card {

    public SphereOfTruth() {
        addStaticEffect(PreventDamageEffect.toYou()
                .from(new PermanentColorInPredicate(Set.of(CardColor.WHITE)))
                .preventing(2));
    }
}
