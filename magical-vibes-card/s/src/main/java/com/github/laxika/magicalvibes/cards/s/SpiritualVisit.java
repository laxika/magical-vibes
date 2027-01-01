package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;


@CardRegistration(set = "SOK", collectorNumber = "29")
public class SpiritualVisit extends Card {

    public SpiritualVisit() {
        addSpellEffect(CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT));
        addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, "{W}"));
    }
}
