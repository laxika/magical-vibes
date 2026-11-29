package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;

@CardRegistration(set = "TLA", collectorNumber = "205")
public class AbandonAttachments extends Card {

    public AbandonAttachments() {
        addSpellEffect(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(2)));
    }
}
