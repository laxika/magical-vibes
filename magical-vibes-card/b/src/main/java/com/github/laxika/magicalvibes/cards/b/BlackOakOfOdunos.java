package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "BNG", collectorNumber = "62")
public class BlackOakOfOdunos extends Card {

    public BlackOakOfOdunos() {
        addActivatedAbility(new ActivatedAbility(
                false, "{B}",
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true)
                                .withDescription("creature"),
                        BoostEffect.self(1, 1)
                ),
                "{B}, Tap another untapped creature you control: This creature gets +1/+1 until end of turn."
        ));
    }
}
