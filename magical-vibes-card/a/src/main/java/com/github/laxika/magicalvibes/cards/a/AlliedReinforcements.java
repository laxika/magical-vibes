package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "OGW", collectorNumber = "15")
public class AlliedReinforcements extends Card {

    public AlliedReinforcements() {
        addSpellEffect(
                CreateTokenEffect.creature("Knight Ally Token", 2, 2, CardColor.WHITE,
                        CardSubtype.KNIGHT, CardSubtype.ALLY)
                        .withAmount(2));
    }
}
