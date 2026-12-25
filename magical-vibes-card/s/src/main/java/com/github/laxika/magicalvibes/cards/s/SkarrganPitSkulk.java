package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesWithLessPowerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;

@CardRegistration(set = "GPT", collectorNumber = "96")
@CardRegistration(set = "DDS", collectorNumber = "50")
@CardRegistration(set = "GK2", collectorNumber = "84")
public class SkarrganPitSkulk extends Card {

    public SkarrganPitSkulk() {
        addStaticEffect(new ConditionalEffect(Conditions.anOpponent(Conditions.wasDealtDamageThisTurn()),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));
        addStaticEffect(new CantBeBlockedByCreaturesWithLessPowerEffect());
    }
}
