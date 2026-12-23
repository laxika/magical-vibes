package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;

@CardRegistration(set = "TDM", collectorNumber = "128")
@CardRegistration(set = "DTK", collectorNumber = "164")
public class TwinBolt extends Card {

    public TwinBolt() {
        target(1, 2).addSpellEffect(DealDividedDamageEffect.chosenAmongAnyTargets(2).requiringTarget());
    }
}
