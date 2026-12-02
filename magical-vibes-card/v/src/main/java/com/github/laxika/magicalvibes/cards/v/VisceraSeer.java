package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;

import java.util.List;

@CardRegistration(set = "M11", collectorNumber = "120")
@CardRegistration(set = "SOC", collectorNumber = "229")
@CardRegistration(set = "C13", collectorNumber = "99")
@CardRegistration(set = "TDC", collectorNumber = "199")
@CardRegistration(set = "LCC", collectorNumber = "213")
public class VisceraSeer extends Card {

    public VisceraSeer() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new ScryEffect(1)),
                "Sacrifice a creature: Scry 1."
        ));
    }
}
