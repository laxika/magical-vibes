package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "129")
public class HighwayRobbery extends Card {

    public HighwayRobbery() {
        addSpellEffect(UnlessPaysEffect.youMayPay(
                AnyOfCost.of(new DiscardCardTypeCost(null, null),
                        new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land")),
                new DrawCardEffect(2)));

        // Plot {1}{R}
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{1}{R}"))));
    }
}
