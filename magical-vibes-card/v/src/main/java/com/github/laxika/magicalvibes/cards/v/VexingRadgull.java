package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerRadCounters;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GiveRadCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ProliferateEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PIP", collectorNumber = "41")
@CardRegistration(set = "PIP", collectorNumber = "569")
public class VexingRadgull extends Card {

    public VexingRadgull() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                SequenceEffect.of(
                        new ConditionalEffect(Conditions.targetPlayer(AmountComparison.atLeast(new ControllerRadCounters(), 1)), new ProliferateEffect()),
                        new ConditionalEffect(new NotCondition(Conditions.targetPlayer(AmountComparison.atLeast(new ControllerRadCounters(), 1))),
                                new GiveRadCountersEffect(2, Subjects.targetPlayer()))
                ));
    }
}
