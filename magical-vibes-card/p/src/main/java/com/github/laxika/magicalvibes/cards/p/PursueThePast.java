package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;

@CardRegistration(set = "SOS", collectorNumber = "216")
public class PursueThePast extends Card {

    public PursueThePast() {
        addSpellEffect(new GainLifeEffect(2));
        addSpellEffect(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(2)));
        addCastingOption(new FlashbackCast("{2}{R}{W}"));
    }
}
