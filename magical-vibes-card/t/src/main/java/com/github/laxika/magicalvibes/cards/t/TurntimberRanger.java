package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;


@CardRegistration(set = "ZEN", collectorNumber = "191")
public class TurntimberRanger extends Card {

    public TurntimberRanger() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.ALLY),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                new MayEffect(
                        SequenceEffect.of(
                                CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN, CardSubtype.WOLF),
                                new ConditionalEffect(HappenedThisWay.created(),
                                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))),
                        "Create a 2/2 green Wolf creature token?"));
    }
}
