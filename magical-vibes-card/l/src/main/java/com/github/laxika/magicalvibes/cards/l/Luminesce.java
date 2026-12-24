package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;

import java.util.Set;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "10E", collectorNumber = "28")
@CardRegistration(set = "CSP", collectorNumber = "14")
public class Luminesce extends Card {

    public Luminesce() {
        addSpellEffect(PreventDamageEffect.dealtBy(new PermanentColorInPredicate(Set.of(CardColor.BLACK, CardColor.RED))));
    }
}
