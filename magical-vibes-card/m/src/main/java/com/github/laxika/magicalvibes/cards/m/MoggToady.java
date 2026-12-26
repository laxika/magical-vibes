package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;

@CardRegistration(set = "NEM", collectorNumber = "95")
public class MoggToady extends Card {

    public MoggToady() {
        PermanentCount creatures = PermanentCount.creaturesYouControl();
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayerHasLess(creatures),
                "you control more creatures than defending player"
        ));
        addStaticEffect(CantAttackOrBlockUnlessEffect.block(
                Conditions.attackingPlayerHasLess(creatures),
                "you control more creatures than attacking player"
        ));
    }
}
