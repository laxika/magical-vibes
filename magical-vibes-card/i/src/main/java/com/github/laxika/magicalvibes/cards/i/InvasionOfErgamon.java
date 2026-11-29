package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.t.TrugaCliffcharger;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "233")
public class InvasionOfErgamon extends Card {

    public InvasionOfErgamon() {
        setBackFaceCard(new TrugaCliffcharger());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.ofTreasureToken(1),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1)));
    }

    @Override
    public String getBackFaceClassName() {
        return "TrugaCliffcharger";
    }
}
