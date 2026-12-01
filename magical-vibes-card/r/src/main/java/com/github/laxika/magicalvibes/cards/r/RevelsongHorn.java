package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "261")
public class RevelsongHorn extends Card {

    public RevelsongHorn() {
        // {1}, {T}, Tap an untapped creature you control: Target creature gets +1/+1 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate())
                                .withDescription("creature"),
                        BoostEffect.target(1, 1)),
                "{1}, {T}, Tap an untapped creature you control: Target creature gets +1/+1 until end of turn.",
                TargetFilters.creature()
        ));
    }
}
