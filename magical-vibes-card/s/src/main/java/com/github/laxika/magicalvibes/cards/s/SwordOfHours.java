package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AmountAtLeast;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOneCountersOnTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "61")
public class SwordOfHours extends Card {

    public SwordOfHours() {
        addTrigger(Triggers.attacks(),
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE));
        addTrigger(Triggers.equippedCreatureDealsCombatDamage(),
                SequenceEffect.of(
                        new RollDiceEffect(12),
                        // The event value is the damage dealt, the X value the result.
                        new ConditionalEffect(
                                new AnyOf(List.of(
                                        AmountAtLeast.atLeast(new XValue(), new Sum(new EventValue(), new Fixed(1))),
                                        new AmountAtLeast(new XValue(), 12))),
                                new DoublePlusOneCountersOnTargetCreatureEffect(Subjects.triggering()))));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
