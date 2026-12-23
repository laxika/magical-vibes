package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "WOE", collectorNumber = "83")
public class CandyGrapple extends Card {

    public CandyGrapple() {
        addStaticEffect(KickerEffect.bargain());
        target(TargetFilters.creature()).addSpellEffect(new ConditionalReplacementEffect(
                new Kicked(),
                BoostEffect.target(-3, -3),
                BoostEffect.target(-5, -5)
        ));
    }
}
