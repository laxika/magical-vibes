package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "5DN", collectorNumber = "136")
public class LunarAvenger extends Card {

    public LunarAvenger() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new ColorsSpentToCast()));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.PLUS_ONE_PLUS_ONE),
                        new GrantChosenKeywordEffect(
                                List.of(Keyword.FLYING, Keyword.FIRST_STRIKE, Keyword.HASTE),
                                Subjects.source())
                ),
                "Remove a +1/+1 counter from this creature: This creature gains your choice of flying, first strike, or haste until end of turn."
        ));
    }
}
