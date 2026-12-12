package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.ColorsSpentToActivate;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AmountAtLeast;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "242")
public class ParagonOfModernity extends Card {

    public ParagonOfModernity() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(new ConditionalReplacementEffect(
                        new AllOf(List.of(
                                new AmountAtLeast(new ColorsSpentToActivate(), 3),
                                new NotCondition(new AmountAtLeast(new ColorsSpentToActivate(), 4)))),
                        BoostEffect.self(1, 1),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))),
                "{3}: This creature gets +1/+1 until end of turn. If exactly three colors of mana were spent to activate this ability, put a +1/+1 counter on it instead."
        ));
    }
}
