package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "BRO", collectorNumber = "170")
@CardRegistration(set = "SOA", collectorNumber = "49")
public class AwakenTheWoods extends Card {

    public AwakenTheWoods() {
        addSpellEffect(
                CreateTokenEffect.creature("Forest Dryad", 1, 1, CardColor.GREEN, CardSubtype.FOREST, CardSubtype.DRYAD)
                        .withAmount(new XValue()).withTypes(CardType.LAND));
    }
}
