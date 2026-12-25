package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.LandsOfSubtypeAddExtraManaEffect;

@CardRegistration(set = "UDS", collectorNumber = "54")
public class BubblingMuck extends Card {

    public BubblingMuck() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new LandsOfSubtypeAddExtraManaEffect(CardSubtype.SWAMP, ManaColor.BLACK)));
    }
}
