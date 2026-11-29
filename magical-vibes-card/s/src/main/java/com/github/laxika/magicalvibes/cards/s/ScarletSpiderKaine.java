package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "143")
@CardRegistration(set = "OM1", collectorNumber = "141")
public class ScarletSpiderKaine extends Card {

    public ScarletSpiderKaine() {
        // Mayhem {B/R}
        addCastingOption(new GraveyardCast(null, "{B/R}", List.of(), new CardDiscardedThisTurn()));

        // When Scarlet Spider enters, you may discard a card. If you do, put a +1/+1 counter on
        // him.
        addTrigger(Triggers.enters(ObjectRelation.THIS), UnlessPaysEffect.youMayPay(
                new DiscardCardTypeCost(null, null), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));
    }
}
