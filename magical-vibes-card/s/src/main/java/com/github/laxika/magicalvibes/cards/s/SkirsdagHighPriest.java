package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "117")
@CardRegistration(set = "INR", collectorNumber = "132")
@CardRegistration(set = "SIS", collectorNumber = "34")
@CardRegistration(set = "2XM", collectorNumber = "106")
@CardRegistration(set = "C14", collectorNumber = "163")
public class SkirsdagHighPriest extends Card {

    public SkirsdagHighPriest() {
        // Morbid — {T}, Tap two untapped creatures you control: Create a 5/5 black Demon creature token with flying.
        // Activate only if a creature died this turn.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        new TapMultiplePermanentsCost(2, new PermanentIsCreaturePredicate(), true),
                        CreateTokenEffect.creature("Demon", 5, 5, CardColor.BLACK, CardSubtype.DEMON)
                                .withKeywords(Keyword.FLYING)
                ),
                "Morbid — {T}, Tap two untapped creatures you control: Create a 5/5 black Demon creature token with flying. Activate only if a creature died this turn.",
                ActivationTimingRestriction.MORBID
        ));
    }
}
