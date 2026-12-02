package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;

import java.util.List;

@CardRegistration(set = "CHK", collectorNumber = "253")
public class Hankyu extends Card {

    public Hankyu() {
        // Equipped creature has "{T}: Put an aim counter on Hankyu." The counters go on the
        // Equipment, not on the creature activating the ability.
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        null,
                        List.of(new PutCountersEffect(Subjects.granter(), CounterType.AIM)),
                        "{T}: Put an aim counter on Hankyu."
                ),
                Subjects.attachedCreature()
        ));

        // Equipped creature has "{T}, Remove all aim counters from Hankyu: This creature deals
        // damage to any target equal to the number of aim counters removed this way." The removal
        // is an additional cost that snapshots the count into X; the damage source is the creature.
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        null,
                        List.of(RemoveXCountersFromSourceCost.allFromGrantingEquipment(CounterType.AIM),
                                DealDamageEffect.toAnyTarget(new XValue())),
                        "{T}, Remove all aim counters from Hankyu: This creature deals damage to any target "
                                + "equal to the number of aim counters removed this way."
                ),
                Subjects.attachedCreature()
        ));

        // Equip {4}
        addActivatedAbility(new EquipActivatedAbility("{4}"));
    }
}
