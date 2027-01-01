package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "M13", collectorNumber = "73")
@CardRegistration(set = "GN3", collectorNumber = "41")
@CardRegistration(set = "NCC", collectorNumber = "234")
public class TalrandsInvocation extends Card {

    public TalrandsInvocation() {
        // Create two 2/2 blue Drake creature tokens with flying.
        addSpellEffect(CreateTokenEffect.creature("Drake", 2, 2, CardColor.BLUE, CardSubtype.DRAKE).withAmount(2)
                .withKeywords(Keyword.FLYING));
    }
}
