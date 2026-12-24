package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "IKO", collectorNumber = "173")
public class ThwartTheEnemy extends Card {

    public ThwartTheEnemy() {
        addSpellEffect(PreventDamageEffect.dealtBy(new PermanentIsCreaturePredicate()).fromSourcesOpponentsControl());
    }
}
