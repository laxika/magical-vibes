package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;

@CardRegistration(set = "FRA", collectorNumber = "25")
public class Countersculpt extends Card {

    public Countersculpt() {
        // As an additional cost to cast this spell, behold a Jace or pay {1}.
        addCastingCost(BeholdCost.orPayMana(CardSubtype.JACE, "{1}"));
        // Counter target spell. Empower Jace 1.
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new EmpowerJaceEffect(1));
    }
}
