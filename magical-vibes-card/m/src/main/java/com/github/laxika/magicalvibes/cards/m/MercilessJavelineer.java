package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "AKH", collectorNumber = "202")
@CardRegistration(set = "AKR", collectorNumber = "245")
public class MercilessJavelineer extends Card {

    public MercilessJavelineer() {
        // {2}, Discard a card: Put a -1/-1 counter on target creature. That creature can't block this turn.
        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        new PutCountersEffect(CounterType.MINUS_ONE_MINUS_ONE, 1),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{2}, Discard a card: Put a -1/-1 counter on target creature. That creature can't block this turn.",
                TargetFilters.creature()));
    }
}
