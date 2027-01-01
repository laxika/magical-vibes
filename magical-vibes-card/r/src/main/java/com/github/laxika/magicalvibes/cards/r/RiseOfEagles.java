package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;


@CardRegistration(set = "JOU", collectorNumber = "49")
public class RiseOfEagles extends Card {

    public RiseOfEagles() {
        addSpellEffect(CreateTokenEffect.creature("Bird", 2, 2, CardColor.BLUE, CardSubtype.BIRD).withAmount(2)
                .withTypes(CardType.ENCHANTMENT).withKeywords(Keyword.FLYING));
        addSpellEffect(new ScryEffect(1));
    }
}
