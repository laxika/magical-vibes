package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "107")
@CardRegistration(set = "GNT", collectorNumber = "35")
public class ThallidSoothsayer extends Card {

    public ThallidSoothsayer() {
        // {2}, Sacrifice a creature: Draw a card.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(SacrificePermanentCost.creature(), new DrawCardEffect()),
                "{2}, Sacrifice a creature: Draw a card."
        ));
    }
}
