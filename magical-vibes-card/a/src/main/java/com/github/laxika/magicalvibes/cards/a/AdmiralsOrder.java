package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Raid;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;

@CardRegistration(set = "RIX", collectorNumber = "31")
public class AdmiralsOrder extends Card {

    public AdmiralsOrder() {
        addCastingOption(new AlternateHandCast(
                "{U}",
                new Raid(),
                false));

        addSpellEffect(new CounterSpellEffect());
    }
}
