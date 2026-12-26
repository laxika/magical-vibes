package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;

@CardRegistration(set = "EXO", collectorNumber = "89")
public class MonstrousHound extends Card {

    public MonstrousHound() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayerHasLess(PermanentCount.landsYouControl()),
                "you control more lands than defending player"
        ));
        addStaticEffect(CantAttackOrBlockUnlessEffect.block(
                Conditions.attackingPlayerHasLess(PermanentCount.landsYouControl()),
                "you control more lands than attacking player"
        ));
    }
}
