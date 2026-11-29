package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Scaled;

@CardRegistration(set = "EXO", collectorNumber = "66")
public class MindMaggots extends Card {

    public MindMaggots() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                DiscardAnyNumberEffect.matching(new CardTypePredicate(CardType.CREATURE), "creature cards"),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE,
                        new Scaled(new AmountThisWay(StepKind.DISCARD), 2))));
    }
}
