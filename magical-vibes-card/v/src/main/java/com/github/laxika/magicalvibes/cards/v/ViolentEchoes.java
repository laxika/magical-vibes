package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;

@CardRegistration(set = "FRA", collectorNumber = "95")
public class ViolentEchoes extends Card {

    public ViolentEchoes() {
        // Violent Echoes deals 6 damage to target creature or planeswalker.
        addSpellEffect(DealDamageEffect.toTargetCreatureOrPlaneswalker(6));
        // If excess damage was dealt to that permanent this way, empower Jace X, where X is that excess damage.
        addSpellEffect(new ConditionalEffect(new EventValueAtLeast(1), new EmpowerJaceEffect(new EventValue())));
    }
}
