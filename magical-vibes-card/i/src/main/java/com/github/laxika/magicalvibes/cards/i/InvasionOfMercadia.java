package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.k.KyrenFlamewright;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "147")
public class InvasionOfMercadia extends Card {

    public InvasionOfMercadia() {
        setBackFaceCard(new KyrenFlamewright());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(2)));
    }

    @Override
    public String getBackFaceClassName() {
        return "KyrenFlamewright";
    }
}
