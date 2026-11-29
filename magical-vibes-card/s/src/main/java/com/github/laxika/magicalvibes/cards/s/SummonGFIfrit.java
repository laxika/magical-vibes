package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "163")
@CardRegistration(set = "FIN", collectorNumber = "369")
public class SummonGFIfrit extends Card {

    public SummonGFIfrit() {
        addTrigger(Triggers.chapter(1),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1)));
        addTrigger(Triggers.chapter(2),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1)));
        addTrigger(Triggers.chapter(3), new AwardManaEffect(ManaColor.RED));
        addTrigger(Triggers.chapter(4), new AwardManaEffect(ManaColor.RED));
    }
}
