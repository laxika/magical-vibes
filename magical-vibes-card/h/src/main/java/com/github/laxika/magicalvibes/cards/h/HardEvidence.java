package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MH2", collectorNumber = "46")
public class HardEvidence extends Card {

    public HardEvidence() {
        addSpellEffect(CreateTokenEffect.creature("Crab", 0, 3, CardColor.BLUE, CardSubtype.CRAB));
        addSpellEffect(CreateTokenEffect.investigate(1));
    }
}
