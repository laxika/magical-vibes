package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "OGW", collectorNumber = "127")
public class BalothPup extends Card {

    public BalothPup() {
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(1, CounterType.PLUS_ONE_PLUS_ONE),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
    }
}
