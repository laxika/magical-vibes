package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.UnlockedRoomDoorsCount;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DSK", collectorNumber = "151")
public class RampagingSoulrager extends Card {

    public RampagingSoulrager() {
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new UnlockedRoomDoorsCount(CountScope.CONTROLLER), 2),
                new StaticBoostEffect(3, 0, Subjects.source())));
    }
}
