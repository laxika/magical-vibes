package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "MSC", collectorNumber = "701")
public class OriginOfThor extends Card {

    public OriginOfThor() {
        addTrigger(Triggers.chapter(1), UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(2)));

        var creatureYouControl = TargetFilters.creatureYouControl();
        addTrigger(Triggers.chapter(2),
                RegisterDelayedControllerSpellCastTriggerEffect.thisTurn(
                        null, List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)))
                .withTargetFilter(creatureYouControl));

        addTrigger(Triggers.chapter(3), DealDamageEffect.to(Subjects.eachOpponent(), new SourcePower())
                .dealtBy(Subjects.target()));
        setSagaChapterTargetFilter(3, Set.of(creatureYouControl));
    }
}
