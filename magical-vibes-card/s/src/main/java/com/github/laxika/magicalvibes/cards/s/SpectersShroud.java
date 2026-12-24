package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DST", collectorNumber = "142")
public class SpectersShroud extends Card {

    public SpectersShroud() {
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(),
                new DiscardEffect(1, Subjects.targetPlayer()));
        addActivatedAbility(new EquipActivatedAbility("{1}"));
    }
}
