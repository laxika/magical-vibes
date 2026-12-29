package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ControllerDealtDamageByAtLeastCreaturesThisTurn;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "ZEN", collectorNumber = "133")
@CardRegistration(set = "DDN", collectorNumber = "67")
@CardRegistration(set = "ARC", collectorNumber = "43")
public class InfernoTrap extends Card {

    public InfernoTrap() {
        addCastingOption(new AlternateHandCast(
                "{R}",
                new ControllerDealtDamageByAtLeastCreaturesThisTurn(2),
                false));
        addSpellEffect(DealDamageEffect.toTargetCreature(4));
    }
}
