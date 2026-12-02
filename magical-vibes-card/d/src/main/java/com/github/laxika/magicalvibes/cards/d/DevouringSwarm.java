package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "M12", collectorNumber = "91")
public class DevouringSwarm extends Card {

    public DevouringSwarm() {
        // Sacrifice a creature: This creature gets +1/+1 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), BoostEffect.self(1, 1)),
                "Sacrifice a creature: This creature gets +1/+1 until end of turn."
        ));
    }
}
