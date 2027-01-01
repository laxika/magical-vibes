package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "BFZ", collectorNumber = "53")
public class UnifiedFront extends Card {

    public UnifiedFront() {
        addSpellEffect(CreateTokenEffect.creature("Kor Ally", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.ALLY)
                .withAmount(new XValue()));
    }
}
