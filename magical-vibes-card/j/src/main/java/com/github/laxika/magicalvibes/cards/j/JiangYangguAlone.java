package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CardsDiscardedOrCycledThisTurn;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.condition.AttacksPlayerAlone;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Jiang Yanggu, Alone — "Whenever a creature you control attacks a player alone, discard a card, then draw a
 * card. Then put a +1/+1 counter on that creature for each card you've discarded this turn."
 */
@CardRegistration(set = "FRA", collectorNumber = "246")
public class JiangYangguAlone extends Card {

    public JiangYangguAlone() {
        // "Attacks a player alone" is part of the trigger event; the counter count is read after the discard.
        addTrigger(Triggers.creatureYouControlAttacks(),
                TriggerOptions.DEFAULT.withEventCondition(new AllOf(List.of(new AttacksAlone(), new AttacksPlayerAlone()))),
                new DiscardEffect(1, Subjects.you()),
                new DrawCardEffect(1),
                PutCountersEffect.onTriggeringPermanent(CounterType.PLUS_ONE_PLUS_ONE, new CardsDiscardedOrCycledThisTurn()));
    }
}
