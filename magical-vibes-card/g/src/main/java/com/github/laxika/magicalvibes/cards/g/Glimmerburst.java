package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;


@CardRegistration(set = "DSK", collectorNumber = "62")
public class Glimmerburst extends Card {

    public Glimmerburst() {
        addSpellEffect(new DrawCardEffect(2));
        addSpellEffect(CreateTokenEffect.creature("Glimmer", 1, 1, CardColor.WHITE, CardSubtype.GLIMMER)
                .withTypes(CardType.ENCHANTMENT));
    }
}
