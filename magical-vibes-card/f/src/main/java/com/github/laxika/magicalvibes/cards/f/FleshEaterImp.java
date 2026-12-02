package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "MBS", collectorNumber = "42")
@CardRegistration(set = "TD2", collectorNumber = "58")
public class FleshEaterImp extends Card {

    public FleshEaterImp() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), BoostEffect.self(1, 1)),
                "Sacrifice a creature: Flesh-Eater Imp gets +1/+1 until end of turn."
        ));
    }
}
