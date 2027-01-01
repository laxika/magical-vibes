package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "166")
@CardRegistration(set = "WHO", collectorNumber = "451")
@CardRegistration(set = "WHO", collectorNumber = "771")
@CardRegistration(set = "WHO", collectorNumber = "1042")
public class VrestinMenoptraLeader extends Card {

    public VrestinMenoptraLeader() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Alien Insect", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.ALIEN, CardSubtype.INSECT)
                        .withAmount(new XValue()).withKeywords(Keyword.FLYING));

        addTrigger(Triggers.youAttack().withFilter(new PermanentHasSubtypePredicate(CardSubtype.INSECT)),
                new PutCountersEffect(Subjects.triggeringAll(), CounterType.PLUS_ONE_PLUS_ONE, 1));
    }
}
