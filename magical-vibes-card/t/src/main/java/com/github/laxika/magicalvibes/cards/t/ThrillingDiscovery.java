package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;

@CardRegistration(set = "STX", collectorNumber = "243")
@CardRegistration(set = "OTC", collectorNumber = "245")
public class ThrillingDiscovery extends Card {

    public ThrillingDiscovery() {
        addSpellEffect(new GainLifeEffect(2));
        addSpellEffect(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null, 2), new DrawCardEffect(3)));
    }
}
