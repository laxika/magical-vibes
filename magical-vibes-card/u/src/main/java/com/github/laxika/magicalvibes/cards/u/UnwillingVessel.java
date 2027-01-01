package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountersOnTriggeringPermanent;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "81")
public class UnwillingVessel extends Card {

    public UnwillingVessel() {
        PutCountersEffect possessionCounter = PutCountersEffect.onSelf(CounterType.POSSESSION);
        addTrigger(List.of(Triggers.enters(Triggers.ENCHANTMENT, ObjectRelation.YOU_CONTROL),
                Triggers.youFullyUnlockRoom()), possessionCounter);

        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spirit", new CountersOnTriggeringPermanent(), CardColor.BLUE,
                        CardSubtype.SPIRIT)
                        .withKeywords(Keyword.FLYING));
    }
}
