package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EchoEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "FUT", collectorNumber = "120")
public class SkizzikSurger extends Card {

    public SkizzikSurger() {
        addStaticEffect(new EchoEffect(
                        SacrificePermanentCost.of(2, new PermanentIsLandPredicate(), "lands")));
    }
}
