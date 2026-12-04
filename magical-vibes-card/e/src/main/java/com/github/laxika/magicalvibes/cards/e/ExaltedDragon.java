package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "EXO", collectorNumber = "6")
@CardRegistration(set = "TPR", collectorNumber = "12")
public class ExaltedDragon extends Card {

    public ExaltedDragon() {
        addStaticEffect(CantAttackOrBlockUnlessPaysEffect.paying(
                SacrificePermanentCost.of(1, new PermanentIsLandPredicate(), "a land"),
                CantAttackOrBlockUnlessPaysEffect.Side.ATTACK));
    }
}
