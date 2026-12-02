package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "WAR", collectorNumber = "216")
public class SolarBlaze extends Card {

    public SolarBlaze() {
        addSpellEffect(DealDamageEffect.eachToItself(Subjects.allCreatures(), new SourcePower()));
    }
}
