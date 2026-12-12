package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FRA", collectorNumber = "51")
public class CastAwayDoubt extends Card {

    public CastAwayDoubt() {
        addSpellEffect(new DrawCardEffect(2));
        addSpellEffect(DealDamageEffect.to(Subjects.eachPlayer(), 2));
    }
}
