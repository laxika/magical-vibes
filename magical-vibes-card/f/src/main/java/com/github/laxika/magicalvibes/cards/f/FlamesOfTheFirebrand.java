package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;

@CardRegistration(set = "M13", collectorNumber = "132")
@CardRegistration(set = "M14", collectorNumber = "139")
public class FlamesOfTheFirebrand extends Card {

    public FlamesOfTheFirebrand() {
        // Flames of the Firebrand deals 3 damage divided as you choose among one, two, or three targets.
        // Each target must be assigned at least 1 damage, so a total of 3 caps the target count at three.
        addSpellEffect(DealDividedDamageEffect.chosenAmongAnyTargets(3).requiringTarget());
    }
}
