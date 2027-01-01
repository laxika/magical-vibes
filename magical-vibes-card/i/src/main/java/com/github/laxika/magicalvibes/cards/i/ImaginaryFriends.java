package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MB1", collectorNumber = "7")
public class ImaginaryFriends extends Card {

    public ImaginaryFriends() {
        // Create three 0/0 white Spirit creature tokens with flying.
        addSpellEffect(CreateTokenEffect.creature("Spirit", 0, 0, CardColor.WHITE, CardSubtype.SPIRIT).withAmount(3)
                .withKeywords(Keyword.FLYING));
    }
}
