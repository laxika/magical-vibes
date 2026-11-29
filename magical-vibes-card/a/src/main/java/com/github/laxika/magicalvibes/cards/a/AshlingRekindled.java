package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ECL", collectorNumber = "124")
@CardRegistration(set = "ECL", collectorNumber = "290")
public class AshlingRekindled extends Card {

    public AshlingRekindled() {
        setBackFaceCard(new AshlingRimebound());

        UnlessPaysEffect discardAndDraw = UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1));
        addTrigger(Triggers.enters(ObjectRelation.THIS), discardAndDraw);
        addTrigger(Triggers.transformsToFrontFace(ObjectRelation.THIS), discardAndDraw);

        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{U}", new TransformSelfEffect())
                        .withPrompt("Pay {U} to transform Ashling?"));
    }

    @Override
    public String getBackFaceClassName() {
        return "AshlingRimebound";
    }
}
