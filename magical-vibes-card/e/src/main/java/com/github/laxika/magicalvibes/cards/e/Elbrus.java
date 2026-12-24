package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.w.WithengarUnbound;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DKA", collectorNumber = "147")
@CardRegistration(set = "V17", collectorNumber = "8")
public class Elbrus extends Card {

    public Elbrus() {
        setBackFaceCard(new WithengarUnbound());

        // Equipped creature gets +1/+0.
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));

        // When equipped creature deals combat damage to a player, unattach Elbrus, then transform it.
        // (The unattach is handled in AnimationResolutionService.resolveTransformSelf: an attached
        // Equipment transforming into a non-Equipment becomes unattached.)
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(), new TransformSelfEffect());

        // Equip {1}
        addActivatedAbility(new EquipActivatedAbility("{1}"));
    }

    @Override
    public String getBackFaceClassName() {
        return "WithengarUnbound";
    }
}
