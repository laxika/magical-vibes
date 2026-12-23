package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WTH", collectorNumber = "88")
@CardRegistration(set = "7ED", collectorNumber = "172")
@CardRegistration(set = "6ED", collectorNumber = "163")
public class AetherFlash extends Card {

    public AetherFlash() {
        // Whenever a creature enters, this enchantment deals 2 damage to it.
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANY),
                DealDamageEffect.to(Subjects.triggering(), 2));
    }
}
