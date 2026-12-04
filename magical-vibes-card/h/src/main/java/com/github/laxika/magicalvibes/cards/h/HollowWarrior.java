package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect.Side;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "PCY", collectorNumber = "138")
public class HollowWarrior extends Card {

    public HollowWarrior() {
        addStaticEffect(CantAttackOrBlockUnlessPaysEffect.paying(
                new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true)
                        .withDescription("creature"),
                Side.ATTACK_OR_BLOCK));
    }
}
