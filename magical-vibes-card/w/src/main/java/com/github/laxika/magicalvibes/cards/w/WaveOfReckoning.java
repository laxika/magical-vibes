package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MMQ", collectorNumber = "56")
@CardRegistration(set = "SOC", collectorNumber = "112")
@CardRegistration(set = "C16", collectorNumber = "79")
public class WaveOfReckoning extends Card {

    public WaveOfReckoning() {
        addSpellEffect(DealDamageEffect.eachToItself(Subjects.allCreatures(), new SourcePower()));
    }
}
