package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;

@CardRegistration(set = "M11", collectorNumber = "125")
public class BloodcrazedGoblin extends Card {

    public BloodcrazedGoblin() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.anOpponent(Conditions.wasDealtDamageThisTurn()),
                "an opponent was dealt damage this turn"
        ));
    }
}
