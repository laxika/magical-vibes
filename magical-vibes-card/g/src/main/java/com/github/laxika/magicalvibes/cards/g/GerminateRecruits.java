package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "FRA", collectorNumber = "9")
public class GerminateRecruits extends Card {

    public GerminateRecruits() {
        // Create X 2/2 colorless Wizard Soldier creature tokens named Cadet,
        // where X is the amount of life you gained this turn.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Cadet", 2, 2, CardSubtype.WIZARD, CardSubtype.SOLDIER)
                .withAmount(new LifeGainedThisTurn(CountScope.CONTROLLER)));
    }
}
