package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "CHK", collectorNumber = "9")
public class EtherealHaze extends Card {

    public EtherealHaze() {
        addSpellEffect(PreventDamageEffect.dealtBy(new PermanentIsCreaturePredicate()));
    }
}
