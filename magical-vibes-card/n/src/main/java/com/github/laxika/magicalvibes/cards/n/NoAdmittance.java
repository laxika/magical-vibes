package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;

@CardRegistration(set = "FRA", collectorNumber = "89")
public class NoAdmittance extends Card {

    public NoAdmittance() {
        // No Admittance deals 3 damage to any target. Empower Jace 1.
        addSpellEffect(DealDamageEffect.toAnyTarget(3));
        addSpellEffect(new EmpowerJaceEffect(1));
    }
}
