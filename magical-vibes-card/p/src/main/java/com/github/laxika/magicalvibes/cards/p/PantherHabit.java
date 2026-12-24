package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MSC", collectorNumber = "112")
@CardRegistration(set = "MSC", collectorNumber = "446")
public class PantherHabit extends Card {

    public PantherHabit() {
        addStaticEffect(PreventDamageEffect.to(Subjects.attachedCreature()).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE, new EventValue())).countingUnpreventable()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
