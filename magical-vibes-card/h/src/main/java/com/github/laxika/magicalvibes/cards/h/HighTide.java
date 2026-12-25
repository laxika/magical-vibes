package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.LandsOfSubtypeAddExtraManaEffect;

@CardRegistration(set = "ME1", collectorNumber = "35")
@CardRegistration(set = "VMA", collectorNumber = "73")
@CardRegistration(set = "DMR", collectorNumber = "54")
@CardRegistration(set = "SLZ", collectorNumber = "18")
@CardRegistration(set = "SLZ", collectorNumber = "139")
@CardRegistration(set = "SLZ", collectorNumber = "260")
public class HighTide extends Card {

    public HighTide() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new LandsOfSubtypeAddExtraManaEffect(CardSubtype.ISLAND, ManaColor.BLUE)));
    }
}
