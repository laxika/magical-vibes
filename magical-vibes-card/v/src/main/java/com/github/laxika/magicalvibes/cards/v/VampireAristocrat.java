package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "M10", collectorNumber = "117")
@CardRegistration(set = "MM3", collectorNumber = "86")
public class VampireAristocrat extends Card {

    public VampireAristocrat() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), BoostEffect.self(2, 2)),
                "Sacrifice a creature: Vampire Aristocrat gets +2/+2 until end of turn."
        ));
    }
}
