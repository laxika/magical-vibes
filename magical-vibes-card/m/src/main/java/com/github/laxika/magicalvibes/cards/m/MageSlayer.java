package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ARB", collectorNumber = "57")
@CardRegistration(set = "HOP", collectorNumber = "91")
@CardRegistration(set = "NEC", collectorNumber = "140")
public class MageSlayer extends Card {

    public MageSlayer() {
        addTrigger(Triggers.attacks(), DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.triggering(),
                new SourcePower()).byTriggeringPermanent());
        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
