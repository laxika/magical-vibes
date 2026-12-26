package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KHM", collectorNumber = "201")
public class ArniSlaysTheTroll extends Card {

    public ArniSlaysTheTroll() {
        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.chapter(1), new FightTargetsEffect());

        target(TargetFilters.creatureYouControl(), 0, 1)
                .addTrigger(Triggers.chapter(2),
                        new AwardManaEffect(ManaColor.RED),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2));

        addTrigger(Triggers.chapter(3),
                new GainLifeEffect(new GreatestPowerAmongControlled()));
    }
}
