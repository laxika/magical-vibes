package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "320")
@CardRegistration(set = "V12", collectorNumber = "9")
@CardRegistration(set = "2XM", collectorNumber = "321")
@CardRegistration(set = "EOS", collectorNumber = "18")
@CardRegistration(set = "EOS", collectorNumber = "63")
@CardRegistration(set = "EOS", collectorNumber = "108")
@CardRegistration(set = "EOS", collectorNumber = "153")
@CardRegistration(set = "SOC", collectorNumber = "380")
@CardRegistration(set = "C15", collectorNumber = "289")
@CardRegistration(set = "C21", collectorNumber = "293")
@CardRegistration(set = "AFC", collectorNumber = "246")
@CardRegistration(set = "FIC", collectorNumber = "402")
@CardRegistration(set = "CMA", collectorNumber = "257")
public class HighMarket extends Card {

    public HighMarket() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {T}, Sacrifice a creature: You gain 1 life.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.creature(),
                        new GainLifeEffect(1)
                ),
                "{T}, Sacrifice a creature: You gain 1 life."
        ));
    }
}
