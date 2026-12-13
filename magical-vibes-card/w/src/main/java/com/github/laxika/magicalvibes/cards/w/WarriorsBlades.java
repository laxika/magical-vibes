package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.amount.CountersOnTargetPermanent;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "163")
public class WarriorsBlades extends Card {

    public WarriorsBlades() {
        // When this Equipment enters, it deals 3 damage to any target and you gain 3 life.
        addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(3), new GainLifeEffect(3));

        // Equipped creature gets +2/+1.
        addStaticEffect(new StaticBoostEffect(2, 1, Subjects.attachedCreature()));

        // Equip {3}. This ability costs {1} less to activate for each +1/+1 counter on the creature it targets.
        addActivatedAbility(new EquipActivatedAbility("{3}", new ReduceActivationCostEffect(
                new CountersOnTargetPermanent(CounterType.PLUS_ONE_PLUS_ONE))));
    }
}
