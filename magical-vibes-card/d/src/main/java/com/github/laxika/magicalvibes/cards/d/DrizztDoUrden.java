package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AFR", collectorNumber = "220")
public class DrizztDoUrden extends Card {

    public DrizztDoUrden() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Guenhwyvar", 4, 1, CardColor.GREEN, CardSubtype.CAT).legendary()
                        .withKeywords(Keyword.TRAMPLE));

        addTrigger(Triggers.creatureDies(
                        new PermanentNotPredicate(new PermanentPowerAtMostSourcePowerPredicate()),
                        ObjectRelation.ANY),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new Max(
                        new Fixed(0), new Sum(new EventValue(), new Scaled(new SourcePower(true), -1)))));
    }
}
