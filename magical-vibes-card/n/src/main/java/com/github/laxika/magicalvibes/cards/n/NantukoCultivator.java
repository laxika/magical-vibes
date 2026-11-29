package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.CounterType;

@CardRegistration(set = "TOR", collectorNumber = "133")
@CardRegistration(set = "MH1", collectorNumber = "173")
@CardRegistration(set = "OTC", collectorNumber = "198")
public class NantukoCultivator extends Card {

    public NantukoCultivator() {
        AmountThisWay discarded = new AmountThisWay(StepKind.DISCARD);
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(SequenceEffect.of(
                        DiscardAnyNumberEffect.matching(new CardTypePredicate(CardType.LAND), "land cards"),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, discarded),
                        new DrawCardEffect(discarded)),
                "Discard any number of land cards to put that many +1/+1 counters on Nantuko Cultivator and draw that many cards?"
        ));
    }
}
