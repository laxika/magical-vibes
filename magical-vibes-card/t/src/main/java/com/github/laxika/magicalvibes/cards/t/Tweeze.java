package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;

@CardRegistration(set = "ECL", collectorNumber = "162")
public class Tweeze extends Card {

    public Tweeze() {
        addSpellEffect(DealDamageEffect.toAnyTarget(3));
        addSpellEffect(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1)));
    }
}
