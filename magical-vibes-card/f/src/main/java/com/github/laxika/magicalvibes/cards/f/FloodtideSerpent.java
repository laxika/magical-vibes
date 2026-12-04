package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect.Side;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;

@CardRegistration(set = "BNG", collectorNumber = "41")
public class FloodtideSerpent extends Card {

    public FloodtideSerpent() {
        addStaticEffect(CantAttackOrBlockUnlessPaysEffect.paying(
                ReturnPermanentToHandCost.youControl(new PermanentIsEnchantmentPredicate(), "enchantment you control"),
                Side.ATTACK));
    }
}
