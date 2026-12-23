package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SOC", collectorNumber = "371")
@CardRegistration(set = "ECC", collectorNumber = "61")
@CardRegistration(set = "EOC", collectorNumber = "21")
@CardRegistration(set = "EOC", collectorNumber = "41")
public class FesteringThicket extends Card {

    public FesteringThicket() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // Cycling {2} ({2}, Discard this card: Draw a card.) — discard cost is intrinsic.
        addCycling("{2}");
    }
}
