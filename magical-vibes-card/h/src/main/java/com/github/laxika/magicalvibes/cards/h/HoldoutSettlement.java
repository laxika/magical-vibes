package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "172")
@CardRegistration(set = "SCD", collectorNumber = "305")
public class HoldoutSettlement extends Card {

    public HoldoutSettlement() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {T}, Tap an untapped creature you control: Add one mana of any color.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate())
                                .withDescription("creature"),
                        new AwardAnyColorManaEffect()),
                "{T}, Tap an untapped creature you control: Add one mana of any color."
        ));
    }
}
