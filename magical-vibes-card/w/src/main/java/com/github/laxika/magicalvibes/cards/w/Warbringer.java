package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.KeywordCost;
import com.github.laxika.magicalvibes.model.effect.ModifyKeywordCostEffect;

@CardRegistration(set = "DTK", collectorNumber = "168")
public class Warbringer extends Card {

    public Warbringer() {
        addCastingOption(new AlternateHandCast("{2}{R}"));
        addStaticEffect(ModifyKeywordCostEffect.reduceYours(KeywordCost.DASH, 2));
    }
}
