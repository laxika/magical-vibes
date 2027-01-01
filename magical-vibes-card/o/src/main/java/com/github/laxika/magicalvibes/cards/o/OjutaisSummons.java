package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "DTK", collectorNumber = "68")
public class OjutaisSummons extends Card {

    public OjutaisSummons() {
        addSpellEffect(
                CreateTokenEffect.creature("Djinn Monk", 2, 2, CardColor.BLUE, CardSubtype.DJINN, CardSubtype.MONK)
                        .withKeywords(Keyword.FLYING));
    }
}
