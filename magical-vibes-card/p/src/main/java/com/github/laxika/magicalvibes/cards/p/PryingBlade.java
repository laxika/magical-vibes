package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "XLN", collectorNumber = "244")
public class PryingBlade extends Card {

    public PryingBlade() {
        // Equipped creature gets +1/+0.
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));

        // Whenever equipped creature deals combat damage to a player, create a Treasure token.
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(), CreateTokenEffect.ofTreasureToken(1));

        // Equip {2}
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
