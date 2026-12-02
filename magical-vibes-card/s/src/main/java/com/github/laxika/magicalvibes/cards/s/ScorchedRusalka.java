package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "GPT", collectorNumber = "74")
@CardRegistration(set = "DDK", collectorNumber = "43")
@CardRegistration(set = "MM3", collectorNumber = "110")
@CardRegistration(set = "RVR", collectorNumber = "122")
public class ScorchedRusalka extends Card {

    public ScorchedRusalka() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(SacrificePermanentCost.creature(), DealDamageEffect.toTargetPlayerOrPlaneswalker(1)),
                "{R}, Sacrifice a creature: This creature deals 1 damage to target player or planeswalker."
        ));
    }
}
