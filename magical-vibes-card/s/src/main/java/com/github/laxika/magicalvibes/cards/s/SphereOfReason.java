package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.CardColor;

import java.util.Set;

@CardRegistration(set = "ODY", collectorNumber = "51")
public class SphereOfReason extends Card {

    public SphereOfReason() {
        addStaticEffect(PreventDamageEffect.toYou()
                .from(new PermanentColorInPredicate(Set.of(CardColor.BLUE)))
                .preventing(2));
    }
}
