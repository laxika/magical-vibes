package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ALL", collectorNumber = "2a")
@CardRegistration(set = "ALL", collectorNumber = "2b")
@CardRegistration(set = "ME2", collectorNumber = "12")
public class ErrandOfDuty extends Card {

    public ErrandOfDuty() {
        // Create a 1/1 white Knight creature token with banding.
        addSpellEffect(CreateTokenEffect.creature("Knight", 1, 1, CardColor.WHITE, CardSubtype.KNIGHT)
                .withKeywords(Keyword.BANDING));
    }
}
