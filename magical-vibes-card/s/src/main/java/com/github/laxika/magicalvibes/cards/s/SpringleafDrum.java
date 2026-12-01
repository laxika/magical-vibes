package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "261")
@CardRegistration(set = "ECL", collectorNumber = "260")
@CardRegistration(set = "BNG", collectorNumber = "162")
@CardRegistration(set = "2XM", collectorNumber = "291")
@CardRegistration(set = "BRR", collectorNumber = "55")
public class SpringleafDrum extends Card {

    public SpringleafDrum() {
        // {T}, Tap an untapped creature you control: Add one mana of any color.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true)
                                .withDescription("creature"),
                        new AwardAnyColorManaEffect()),
                "{T}, Tap an untapped creature you control: Add one mana of any color."
        ));
    }
}
